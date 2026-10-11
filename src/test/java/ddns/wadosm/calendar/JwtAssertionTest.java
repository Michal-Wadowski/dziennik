package ddns.wadosm.calendar;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAssertionTest {

    private static final int KEY_SIZE = 2048;
    private static final Instant NOW = Instant.parse("2026-10-10T10:00:00Z");

    @Test
    void creates_assertion_signed_with_service_account_key() throws Exception {
        KeyPair keys = rsaKeys();
        ServiceAccountKey account = new ServiceAccountKey("dziennik@project.iam.gserviceaccount.com", pem(keys),
                "https://oauth2.googleapis.com/token");

        String[] jwt = JwtAssertion.create(account, GoogleAccessTokens.CALENDAR_EVENTS_SCOPE, NOW).split("\\.");

        assertThat(decode(jwt[0])).isEqualTo("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        assertThat(decode(jwt[1])).contains(
                "\"iss\":\"dziennik@project.iam.gserviceaccount.com\"",
                "\"scope\":\"https://www.googleapis.com/auth/calendar.events\"",
                "\"aud\":\"https://oauth2.googleapis.com/token\"",
                "\"iat\":" + NOW.getEpochSecond(),
                "\"exp\":" + NOW.plusSeconds(3600).getEpochSecond());
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(keys.getPublic());
        signature.update((jwt[0] + "." + jwt[1]).getBytes(StandardCharsets.UTF_8));
        assertThat(signature.verify(Base64.getUrlDecoder().decode(jwt[2]))).isTrue();
    }

    @Test
    void hides_private_key_in_to_string() {
        assertThat(new ServiceAccountKey("a@b", "SECRET", "https://t").toString()).doesNotContain("SECRET");
    }

    private static KeyPair rsaKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(KEY_SIZE);
        return generator.generateKeyPair();
    }

    // Same format as "private_key" in Google JSON keys
    private static String pem(KeyPair keys) {
        return "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder().encodeToString(keys.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
    }

    private static String decode(String part) {
        return new String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8);
    }
}
