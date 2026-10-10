package ddns.wadosm.librus;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Anonymised Librus pages from src/test/resources/raw-responses (originals are in its gitignored original/ folder).
 */
public final class RawResponses {

    private static final String RAW_RESPONSES_DIR = "/raw-responses/";

    private RawResponses() {
    }

    public static String read(String path) {
        try (InputStream input = Objects.requireNonNull(RawResponses.class.getResourceAsStream(RAW_RESPONSES_DIR + path), "No raw response " + path)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
