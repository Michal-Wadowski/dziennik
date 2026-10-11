package ddns.wadosm.store;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Hashes {

    private static final String ALGORITHM = "SHA-256";
    private static final int SHORT_HASH_BYTES = 8;

    private Hashes() {
    }

    public static String sha256(String text) {
        return HexFormat.of().formatHex(digest(text));
    }

    /**
     * Short hash for building keys from content that has no id.
     */
    public static String shortHash(String text) {
        byte[] digest = digest(text);
        return HexFormat.of().formatHex(digest, 0, SHORT_HASH_BYTES);
    }

    private static byte[] digest(String text) {
        try {
            return MessageDigest.getInstance(ALGORITHM).digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(ALGORITHM + " is always available", e);
        }
    }
}
