package ddns.wadosm.librus.http;

import org.junit.jupiter.api.Test;

import java.util.List;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

class CookiesTest {

    @Test
    void keepsOnlyNameAndValueOfSetCookie() {
        Cookies cookies = Cookies.empty().with(List.of("DZIENNIKSID=A13~abc; path=/; secure; HttpOnly"));

        assertThat(cookies.values()).containsExactly(entry("DZIENNIKSID", "A13~abc"));
    }

    @Test
    void lastValueOfRepeatedCookieWins() {
        Cookies cookies = Cookies.empty().with(List.of("SDZIENNIKSID=first; path=/", "SDZIENNIKSID=second; path=/"));

        assertThat(cookies.values()).containsExactly(entry("SDZIENNIKSID", "second"));
    }

    @Test
    void keepsValueContainingEqualsSign() {
        Cookies cookies = Cookies.empty().with(List.of("oauth_token=abc%2F%3D=; path=/"));

        assertThat(cookies.values()).containsExactly(entry("oauth_token", "abc%2F%3D="));
    }

    @Test
    void mergesWithExistingCookiesWithoutModifyingThem() {
        Cookies original = Cookies.empty().with(List.of("a=1"));

        Cookies merged = original.with(List.of("b=2", "a=3"));

        assertThat(original.values()).containsExactly(entry("a", "1"));
        assertThat(merged.values()).containsExactly(entry("a", "3"), entry("b", "2"));
    }

    @Test
    void buildsCookieHeader() {
        Cookies cookies = Cookies.empty().with(List.of("a=1", "b=2"));

        assertThat(cookies.header()).contains("a=1; b=2");
    }

    @Test
    void hasNoHeaderWhenEmpty() {
        assertThat(Cookies.empty().header()).isEmpty();
    }
}
