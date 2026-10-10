package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.auth.LibrusAuthenticator;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.auth.MessagesLogon;
import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;
import ddns.wadosm.librus.session.SessionStore;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpMethod;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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
    private static final int UNAUTHORIZED = 401;
    private static final String INBOX_PATH = "/api/inbox/messages?page=1&limit=10";
    private static final String INBOX_JSON = "{\"data\":[{\"messageId\":\"1\"}],\"total\":1}";
    private static final Cookies MESSAGES = Cookies.empty().with(List.of("DZIENNIKSID=A30~msg"));

    @Mock
    LibrusHttp http;

    @Mock
    LibrusAuthenticator authenticator;

    @Mock
    MessagesLogon messagesLogon;

    @Mock
    SessionStore sessionStore;

    private LibrusConnector connector;

    @BeforeEach
    void setUp() {
        connector = new LibrusConnector(http, authenticator, messagesLogon, sessionStore, ObjectMapper.getDefault());
    }

    @Test
    void fetches_with_stored_session_without_logging_in() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(authenticator, never()).logIn();
        verify(sessionStore, never()).save(any());
    }

    @Test
    void logs_in_and_stores_session_when_none_stored() {
        when(sessionStore.load()).thenReturn(Optional.empty());
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(sessionStore).save(FRESH);
    }

    @Test
    void logs_in_again_and_retries_when_session_forbidden() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(response(FORBIDDEN, Optional.empty()));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        String html = connector.fetchHtml(HOME_PATH);

        assertThat(html).isEqualTo("<html>home</html>");
        verify(sessionStore).save(FRESH);
    }

    @Test
    void logs_in_again_when_redirected_to_login_page() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(response(FOUND, Optional.of("https://synergia.librus.pl/loguj")));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        assertThat(connector.fetchHtml(HOME_PATH)).isEqualTo("<html>home</html>");
    }

    @Test
    void logs_in_again_when_answered_with_access_denied_page() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(ok("<div class=\"container\"><h2 class=\"inside\">Brak dostępu</h2></div>"));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), eq(FRESH.synergia()))).thenReturn(ok("<html>home</html>"));

        assertThat(connector.fetchHtml(HOME_PATH)).isEqualTo("<html>home</html>");
        verify(sessionStore).save(FRESH);
    }

    @Test
    void fails_when_fresh_session_rejected_too() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(authenticator.logIn()).thenReturn(FRESH);
        when(http.synergia(any(), any())).thenReturn(response(FORBIDDEN, Optional.empty()));

        assertThatThrownBy(() -> connector.fetchHtml(HOME_PATH)).isInstanceOf(LibrusLoginException.class);
    }

    @Test
    void stores_cookies_rotated_by_server() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), any())).thenReturn(new LibrusResponse(OK, "", List.of("DZIENNIKSID=A13~rotated"), Optional.empty()));

        connector.fetchHtml(HOME_PATH);

        verify(sessionStore).save(STORED.withSynergia(STORED.synergia().with(List.of("DZIENNIKSID=A13~rotated"))));
    }

    @Test
    void submits_form_to_synergia_page() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), eq(STORED.synergia()))).thenReturn(ok("<html>listopad</html>"));

        SequencedMap<String, String> fields = new LinkedHashMap<>();
        fields.put("requestkey", "tok/en=");
        fields.put("miesiac", "11");

        String html = connector.submitForm("/terminarz", fields);

        assertThat(html).isEqualTo("<html>listopad</html>");
        verify(http).synergia(argThat(request -> request.getMethod() == HttpMethod.POST
                && request.getPath().equals("/terminarz")
                && "requestkey=tok%2Fen%3D&miesiac=11".equals(request.getBody(String.class).orElse(null))
                && "https://synergia.librus.pl/terminarz".equals(request.getHeaders().get(HttpHeaders.REFERER))), eq(STORED.synergia()));
    }

    @Test
    void parses_json() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(http.synergia(any(), any())).thenReturn(ok("{\"number\":\"16\"}"));

        Map<?, ?> json = connector.fetchJson("/api/lucky", Map.class);

        assertThat(json.get("number")).isEqualTo("16");
    }

    @Test
    void opens_messages_session_when_missing_and_stores_it() {
        LibrusSession withMessages = STORED.withWiadomosci(MESSAGES);
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(messagesLogon.open(STORED)).thenReturn(Optional.of(withMessages));
        when(http.wiadomosci(any(), eq(MESSAGES))).thenReturn(ok(INBOX_JSON));

        Map<?, ?> inbox = connector.fetchMessagesJson(INBOX_PATH, Map.class);

        assertThat(inbox.get("total")).isEqualTo(1);
        verify(sessionStore).save(withMessages);
        verify(authenticator, never()).logIn();
    }

    @Test
    void uses_stored_messages_session() {
        when(sessionStore.load()).thenReturn(Optional.of(STORED.withWiadomosci(MESSAGES)));
        when(http.wiadomosci(any(), eq(MESSAGES))).thenReturn(ok(INBOX_JSON));

        connector.fetchMessagesJson(INBOX_PATH, Map.class);

        verify(messagesLogon, never()).open(any());
    }

    @Test
    void reopens_messages_session_when_unauthorized() {
        LibrusSession expired = STORED.withWiadomosci(Cookies.empty().with(List.of("DZIENNIKSID=A30~expired")));
        LibrusSession reopened = STORED.withWiadomosci(MESSAGES);
        when(sessionStore.load()).thenReturn(Optional.of(expired));
        when(http.wiadomosci(any(), eq(expired.wiadomosci()))).thenReturn(response(UNAUTHORIZED, Optional.empty()));
        when(messagesLogon.open(expired)).thenReturn(Optional.of(reopened));
        when(http.wiadomosci(any(), eq(MESSAGES))).thenReturn(ok(INBOX_JSON));

        Map<?, ?> inbox = connector.fetchMessagesJson(INBOX_PATH, Map.class);

        assertThat(inbox.get("total")).isEqualTo(1);
        verify(sessionStore).save(reopened);
    }

    @Test
    void logs_in_when_synergia_rejects_messages_hand_over() {
        LibrusSession freshWithMessages = FRESH.withWiadomosci(MESSAGES);
        when(sessionStore.load()).thenReturn(Optional.of(STORED));
        when(messagesLogon.open(STORED)).thenReturn(Optional.empty());
        when(authenticator.logIn()).thenReturn(FRESH);
        when(messagesLogon.open(FRESH)).thenReturn(Optional.of(freshWithMessages));
        when(http.wiadomosci(any(), eq(MESSAGES))).thenReturn(ok(INBOX_JSON));

        connector.fetchMessagesJson(INBOX_PATH, Map.class);

        verify(sessionStore).save(FRESH);
        verify(sessionStore).save(freshWithMessages);
    }

    private static LibrusSession session(String tokenCookie) {
        return new LibrusSession(Cookies.empty(), Cookies.empty().with(List.of(tokenCookie)), Cookies.empty(), Instant.EPOCH);
    }

    private static LibrusResponse ok(String body) {
        return new LibrusResponse(OK, body, List.of(), Optional.empty());
    }

    private static LibrusResponse response(int status, Optional<String> location) {
        return new LibrusResponse(status, "", List.of(), location);
    }
}
