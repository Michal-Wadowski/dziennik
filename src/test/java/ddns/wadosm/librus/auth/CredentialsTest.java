package ddns.wadosm.librus.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialsTest {

    @Test
    void hidesPasswordInToString() {
        assertThat(new Credentials("user", "secret").toString()).contains("user").doesNotContain("secret");
    }
}
