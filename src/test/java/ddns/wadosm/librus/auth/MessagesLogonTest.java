package ddns.wadosm.librus.auth;

import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;
import io.micronaut.http.MutableHttpRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagesLogonTest {

    private static final String LOGON_URL = "https://wiadomosci.librus.pl/pobierz16/MultiDomainLogon/token/T0K%3D/login/bG9naW4/target/L25vd3k/from/c3luZXJnaWE";
    private static final LibrusSession SESSION = new LibrusSession(
            Cookies.empty(), Cookies.empty().with(List.of("oauth_token=tok")), Cookies.empty(), Instant.EPOCH);
    private static final int OK = 200;
    private static final int FOUND = 302;
    private static final int FORBIDDEN = 403;

    @Mock
    LibrusHttp http;

    private MessagesLogon messagesLogon;

    @BeforeEach
    void setUp() {
        messagesLogon = new MessagesLogon(http);
    }

    @Test
    void opens_messages_session_from_synergia_hand_over() {
        when(http.synergia(any(), eq(SESSION.synergia()))).thenReturn(redirect(LOGON_URL, "DZIENNIKSID=A16~syn"));
        when(http.wiadomosci(any(), eq(Cookies.empty()))).thenReturn(redirect("/nowy", "DZIENNIKSID=A30~msg"));

        Optional<LibrusSession> opened = messagesLogon.open(SESSION);

        assertThat(opened).hasValueSatisfying(session -> {
            assertThat(session.wiadomosci().values()).containsEntry("DZIENNIKSID", "A30~msg");
            assertThat(session.synergia().values()).containsEntry("oauth_token", "tok").containsEntry("DZIENNIKSID", "A16~syn");
        });
    }

    @Test
    void passes_one_time_token_url_unchanged() {
        when(http.synergia(any(), any())).thenReturn(redirect(LOGON_URL));
        when(http.wiadomosci(any(), any())).thenReturn(redirect("/nowy", "DZIENNIKSID=A30~msg"));

        messagesLogon.open(SESSION);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<MutableHttpRequest<?>> request = (ArgumentCaptor) ArgumentCaptor.forClass(MutableHttpRequest.class);
        verify(http).wiadomosci(request.capture(), any());
        assertThat(request.getValue().getUri()).hasToString("/pobierz16/MultiDomainLogon/token/T0K%3D/login/bG9naW4/target/L25vd3k/from/c3luZXJnaWE");
    }

    @Test
    void is_empty_when_synergia_redirects_to_login() {
        when(http.synergia(any(), any())).thenReturn(redirect("https://synergia.librus.pl/loguj"));

        assertThat(messagesLogon.open(SESSION)).isEmpty();
        verify(http, never()).wiadomosci(any(), any());
    }

    @Test
    void is_empty_when_synergia_forbids() {
        when(http.synergia(any(), any())).thenReturn(new LibrusResponse(FORBIDDEN, "Brak dostępu", List.of(), Optional.empty()));

        assertThat(messagesLogon.open(SESSION)).isEmpty();
    }

    @Test
    void fails_when_logon_sets_no_session_cookie() {
        when(http.synergia(any(), any())).thenReturn(redirect(LOGON_URL));
        when(http.wiadomosci(any(), any())).thenReturn(new LibrusResponse(OK, "", List.of(), Optional.empty()));

        assertThatThrownBy(() -> messagesLogon.open(SESSION))
                .isInstanceOf(LibrusLoginException.class)
                .hasMessageContaining("DZIENNIKSID");
    }

    private static LibrusResponse redirect(String location, String... setCookies) {
        return new LibrusResponse(FOUND, "", List.of(setCookies), Optional.of(location));
    }
}
