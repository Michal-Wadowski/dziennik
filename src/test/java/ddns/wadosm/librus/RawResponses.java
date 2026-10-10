package ddns.wadosm.librus;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Anonymised Librus pages from src/test/resources/raw-responses (originals are in its gitignored original/ folder).
 */
public final class RawResponses {

    private static final String RAW_RESPONSES_DIR = "/raw-responses/";

    private RawResponses() {
    }

    public static String read(String path) {
        return find(path).orElseThrow(() -> new IllegalArgumentException("No raw response " + path));
    }

    // Originals are gitignored, so they may be missing
    public static Optional<String> find(String path) {
        return Optional.ofNullable(RawResponses.class.getResourceAsStream(RAW_RESPONSES_DIR + path))
                .map(RawResponses::readFully);
    }

    private static String readFully(InputStream input) {
        try (input) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
