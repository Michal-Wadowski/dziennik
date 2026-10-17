package ddns.wadosm.notify;

import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Failures are logged, never thrown: at worst a message is repeated after a restart.
 */
@Slf4j
@Singleton
public class FileNotificationStore implements NotificationStore {

    private static final String TEMP_SUFFIX = ".tmp";

    private final ObjectMapper objectMapper;
    private final Path stateFile;

    public FileNotificationStore(ObjectMapper objectMapper, NotifyProperties properties) {
        this.objectMapper = objectMapper;
        this.stateFile = Path.of(properties.stateFile());
    }

    @Override
    public NotificationState load() {
        if (Files.notExists(stateFile)) {
            return NotificationState.NONE;
        }
        try {
            return objectMapper.readValue(Files.readAllBytes(stateFile), NotificationState.class);
        } catch (IOException e) {
            log.warn("Ignoring unreadable notification state {}", stateFile, e);
            return NotificationState.NONE;
        }
    }

    @Override
    public void save(NotificationState state) {
        try {
            Files.createDirectories(stateFile.toAbsolutePath().getParent());
            Path tempFile = stateFile.resolveSibling(stateFile.getFileName() + TEMP_SUFFIX);
            Files.write(tempFile, objectMapper.writeValueAsBytes(state));
            Files.move(tempFile, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            log.warn("Cannot save notification state to {}", stateFile, e);
        }
    }
}
