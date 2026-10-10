package ddns.wadosm.librus;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Anonymised Librus pages from src/test/resources/fixtures.
 */
public final class Fixtures {

    private static final String FIXTURES_DIR = "/fixtures/";

    private Fixtures() {
    }

    public static String read(String path) {
        try (InputStream input = Objects.requireNonNull(Fixtures.class.getResourceAsStream(FIXTURES_DIR + path), "No fixture " + path)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
