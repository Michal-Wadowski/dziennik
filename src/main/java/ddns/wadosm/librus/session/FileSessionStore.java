package ddns.wadosm.librus.session;

import ddns.wadosm.librus.LibrusProperties;

import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;

@Slf4j
@Singleton
public class FileSessionStore implements SessionStore {

    private static final String OWNER_ONLY_PERMISSIONS = "rw-------";
    private static final String TEMP_SUFFIX = ".tmp";

    private final ObjectMapper objectMapper;
    private final Path sessionFile;

    public FileSessionStore(ObjectMapper objectMapper, LibrusProperties properties) {
        this.objectMapper = objectMapper;
        this.sessionFile = Path.of(properties.sessionFile());
    }

    @Override
    public Optional<LibrusSession> load() {
        if (Files.notExists(sessionFile)) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(Files.readAllBytes(sessionFile), LibrusSession.class));
        } catch (IOException e) {
            log.warn("Ignoring unreadable session file {}", sessionFile, e);
            return Optional.empty();
        }
    }

    // Written to a temp file and moved, so a concurrent reader never sees a half-written session
    @Override
    public void save(LibrusSession session) {
        try {
            Files.createDirectories(sessionFile.toAbsolutePath().getParent());
            Path tempFile = sessionFile.resolveSibling(sessionFile.getFileName() + TEMP_SUFFIX);
            Files.write(tempFile, objectMapper.writeValueAsBytes(session));
            restrictToOwner(tempFile);
            Files.move(tempFile, sessionFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save Librus session to " + sessionFile, e);
        }
    }

    // Session cookies grant access to the account
    private static void restrictToOwner(Path file) throws IOException {
        try {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString(OWNER_ONLY_PERMISSIONS));
        } catch (UnsupportedOperationException e) {
            log.debug("POSIX permissions not supported for {}", file);
        }
    }
}
