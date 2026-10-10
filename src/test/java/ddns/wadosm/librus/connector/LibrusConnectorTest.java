package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.auth.LibrusAuthenticator;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;
import ddns.wadosm.librus.session.SessionStore;

import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibrusConnectorTest {

    private static final String HOME_PATH = "/rodzic/index";
    private static final LibrusSession STORED = session("oauth_token=stored");
    private static final LibrusSession FRESH = session("oauth_token=fresh");
    private static final int OK = 200;
    private static final int FORBIDDEN = 403;
    private static final int FOUND = 302;

    @Mock
    LibrusHttp http;

    @Mock
    LibrusAuthenticator authenticator;

    @Mock
    SessionStore sessionStore;

    private LibrusConnector connector;

    @BeforeEach
    void setUp() {
        connector = new LibrusConnector(http, authenticator, sessionStore, ObjectMapper.getDefault());
    }

    @Test
    void fetchesWithStoredSessionWithoutLoggingIn() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(authenticator, never()).logIn();
        verify(sessionStore, never()).save(any());
    }

    @Test
    void logsInAndStoresSessionWhenNoneStored() {
        when(sessionStore.load()).thenReturn(Optional.empty());
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(sessionStore).save(FRESH);
    }

    @Test
    void logsInAgainAndRetriesWhenSessionForbidden() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(response(FORBIDDEN, Optional.empty()));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(sessionStore).save(FRESH);
    }

    @Test
    void logsInAgainWhenRedirectedToLoginPage() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(response(FOUND, Optional.of("https://synergia.librus.pl/loguj")));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        assertThat(connector.fetchHtml(HOME_PATH)).isEqualTo("<html>home</html>");
    }

    @Test
    void failsWhenFreshSessionRejectedToo() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), any())).thenReturn(response(FORBIDDEN, Optional.empty()));

        assertThatThrownBy(() -> connector.fetchHtml(HOME_PATH)).isInstanceOf(LibrusLoginException.class);
    }

    @Test
    void storesCookiesRotatedByServer() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), any())).thenReturn(new LibrusResponse(OK, "", List.of("DZIENNIKSID=A13~rotated"), Optional.empty()));

        connector.fetchHtml(HOME_PATH);

        verify(sessionStore).save(STORED.withSynergia(STORED.synergia().with(List.of("DZIENNIKSID=A13~rotated"))));
    }

    @Test
    void parsesJson() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), any())).thenReturn(ok("{\"number\":\"16\"}"));

        Map<?, ?> json = connector.fetchJson("/api/lucky", Map.class);

        assertThat(json.get("number")).isEqualTo("16");
    }

    private static LibrusSession session(String tokenCookie) {
        return new LibrusSession(Cookies.empty(), Cookies.empty().with(List.of(tokenCookie)), Instant.EPOCH);
    }

    private static LibrusResponse ok(String body) {
        return new LibrusResponse(OK, body, List.of(), Optional.empty());
    }

    private static LibrusResponse response(int status, Optional<String> location) {
        return new LibrusResponse(status, "", List.of(), location);
    }
}
