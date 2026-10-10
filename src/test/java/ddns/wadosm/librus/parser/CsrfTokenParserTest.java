package ddns.wadosm.librus.parser;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsrfTokenParserTest {

    private final CsrfTokenParser parser = new CsrfTokenParser();

    @Test
    void extracts_token_from_embedded_script() {
        String html = """
                <script type="text/javascript">
                    var csrfTokenName = "requestkey";
                    var csrfTokenValue = "TEST_CSRF_TOKEN=";
                </script>""";

        assertThat(parser.parse(html)).isEqualTo("TEST_CSRF_TOKEN=");
    }

    @Test
    void accepts_single_quotes() {
        assertThat(parser.parse("var csrfTokenValue='abc';")).isEqualTo("abc");
    }

    @Test
    void fails_when_token_missing() {
        assertThatThrownBy(() -> parser.parse("<html>Brak dostępu</html>"))
                .isInstanceOf(LibrusContentException.class)
                .hasMessageContaining("CSRF");
    }
}
