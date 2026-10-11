package ddns.wadosm.calendar;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Signed JWT a service account exchanges for an access token (OAuth 2.0 JWT bearer grant, RS256).
 */
final class JwtAssertion {

    private static final String HEADER = "{\"alg\":\"RS256\",\"typ\":\"JWT\"}";
    private static final String SIGNATURE_ALGORITHM = "SHA256withRSA";
    private static final String KEY_ALGORITHM = "RSA";
    private static final String PEM_LINE = "-----[A-Z ]+-----";
    private static final Duration LIFETIME = Duration.ofHours(1);
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();

    private JwtAssertion() {
    }

    static String create(ServiceAccountKey key, String scope, Instant now) {
        String claims = "{\"iss\":\"" + key.clientEmail() + "\",\"scope\":\"" + scope + "\",\"aud\":\"" + key.tokenUri()
                + "\",\"iat\":" + now.getEpochSecond() + ",\"exp\":" + now.plus(LIFETIME).getEpochSecond() + "}";
        String unsigned = encode(HEADER) + "." + encode(claims);
        return unsigned + "." + BASE64_URL.encodeToString(sign(unsigned, privateKey(key.privateKey())));
    }

    static PrivateKey privateKey(String pem) {
        byte[] der = Base64.getMimeDecoder().decode(pem.replaceAll(PEM_LINE, "").strip());
        try {
            return KeyFactory.getInstance(KEY_ALGORITHM).generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Invalid service account private key", e);
        }
    }

    private static byte[] sign(String content, PrivateKey key) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initSign(key);
            signature.update(content.getBytes(StandardCharsets.UTF_8));
            return signature.sign();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot sign JWT", e);
        }
    }

    private static String encode(String json) {
        return BASE64_URL.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
