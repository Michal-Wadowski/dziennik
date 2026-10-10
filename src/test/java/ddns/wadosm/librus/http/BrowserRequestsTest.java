package ddns.wadosm.librus.http;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BrowserRequestsTest {

    @Test
    void urlEncodesFormNamesAndValues() {
        String body = BrowserRequests.formBody(Map.entry("login", "a b&c=ś"), Map.entry("pass", "p@ss&w=rd"));

        assertThat(body).isEqualTo("login=a+b%26c%3D%C5%9B&pass=p%40ss%26w%3Drd");
    }

    @Test
    void keepsQueryEncodedWhenExtractingPathAndQuery() {
        String pathAndQuery = BrowserRequests.pathAndQuery("https://synergia.librus.pl/loguj/portalRodzina?code=4f%2Fet%3D&state=2e4d");

        assertThat(pathAndQuery).isEqualTo("/loguj/portalRodzina?code=4f%2Fet%3D&state=2e4d");
    }

    @Test
    void extractsPathWithoutQuery() {
        assertThat(BrowserRequests.pathAndQuery("https://api.librus.pl/OAuth/Authorization")).isEqualTo("/OAuth/Authorization");
    }
}
