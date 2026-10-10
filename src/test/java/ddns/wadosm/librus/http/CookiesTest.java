package ddns.wadosm.librus.http;

import org.junit.jupiter.api.Test;

import java.util.List;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

class CookiesTest {

    @Test
    void keeps_only_name_and_value_of_set_cookie() {
        Cookies cookies = Cookies.empty().with(List.of("DZIENNIKSID=A13~abc; path=/; secure; HttpOnly"));

        assertThat(cookies.values()).containsExactly(entry("DZIENNIKSID", "A13~abc"));
    }

    @Test
    void last_value_of_repeated_cookie_wins() {
        Cookies cookies = Cookies.empty().with(List.of("SDZIENNIKSID=first; path=/", "SDZIENNIKSID=second; path=/"));

        assertThat(cookies.values()).containsExactly(entry("SDZIENNIKSID", "second"));
    }

    @Test
    void keeps_value_containing_equals_sign() {
        Cookies cookies = Cookies.empty().with(List.of("oauth_token=abc%2F%3D=; path=/"));

        assertThat(cookies.values()).containsExactly(entry("oauth_token", "abc%2F%3D="));
    }

    @Test
    void merges_with_existing_cookies_without_modifying_them() {
        Cookies original = Cookies.empty().with(List.of("a=1"));

        Cookies merged = original.with(List.of("b=2", "a=3"));

        assertThat(original.values()).containsExactly(entry("a", "1"));
        assertThat(merged.values()).containsExactly(entry("a", "3"), entry("b", "2"));
    }

    @Test
    void builds_cookie_header() {
        Cookies cookies = Cookies.empty().with(List.of("a=1", "b=2"));

        assertThat(cookies.header()).contains("a=1; b=2");
    }

    @Test
    void has_no_header_when_empty() {
        assertThat(Cookies.empty().header()).isEmpty();
    }
}
