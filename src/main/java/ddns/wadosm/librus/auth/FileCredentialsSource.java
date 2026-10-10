package ddns.wadosm.librus.auth;

import ddns.wadosm.librus.LibrusProperties;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Singleton
@RequiredArgsConstructor
class FileCredentialsSource implements CredentialsSource {

    private final LibrusProperties properties;

    @Override
    public Credentials credentials() {
        return new Credentials(read(properties.usernameFile()), read(properties.passwordFile()));
    }

    private static String read(String file) {
        Path path = Path.of(file);
        try {
            return Files.readString(path).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read Librus credentials from " + path, e);
        }
    }
}
