package ddns.wadosm.librus.auth;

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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibrusAuthenticatorTest {

    private static final Instant NOW = Instant.parse("2026-10-10T10:00:00Z");
    private static final String AUTHORIZATION_URL = "https://api.librus.pl/OAuth/Authorization?client_id=46&response_type=code&scope=mydata&state=st";
    private static final String CODE_URL = "https://synergia.librus.pl/loguj/portalRodzina?code=c%2Fd%3D&state=st";
    private static final String LOGIN_OK = "{\"status\":\"ok\",\"goTo\":\"\\/OAuth\\/Authorization\\/2FA?client_id=46\"}";
    private static final int OK = 200;
    private static final int FOUND = 302;

    @Mock
    LibrusHttp http;

    @Mock
    CredentialsSource credentialsSource;

    private LibrusAuthenticator authenticator;

    @BeforeEach
    void setUp() {
        authenticator = new LibrusAuthenticator(http, credentialsSource, Clock.fixed(NOW, ZoneOffset.UTC));
        when(credentialsSource.credentials()).thenReturn(new Credentials("user", "secret"));
    }

    @Test
    void creates_session_with_cookies_collected_along_the_flow() {
        stubSynergia(
                redirect(AUTHORIZATION_URL, "SDZIENNIKSID=syn1", "oauth_state=st"),
                response(FOUND, "", "SDZIENNIKSID=syn2", "oauth_token=tok"));
        stubApi(
                redirect("/OAuth/Authorization?client_id=46", "SDZIENNIKSID=old", "SDZIENNIKSID=api", "DZIENNIKSID=A01~api"),
                response(OK, "<html>"),
                response(OK, "{\"is_needed\":false}"),
                response(OK, LOGIN_OK),
                response(OK, "", "DeviceCookie=dev"),
                redirect(CODE_URL));

        LibrusSession session = authenticator.logIn();

        assertThat(session.api().values())
                .containsEntry("SDZIENNIKSID", "api")
                .containsEntry("DeviceCookie", "dev");
        assertThat(session.synergia().values())
                .containsEntry("SDZIENNIKSID", "syn2")
                .containsEntry("oauth_state", "st")
                .containsEntry("oauth_token", "tok");
        assertThat(session.createdAt()).isEqualTo(NOW);
    }

    @Test
    void follows_redirects_keeping_their_encoded_query() {
        stubSynergia(redirect(AUTHORIZATION_URL), response(FOUND, "", "oauth_token=tok"));
        stubApi(redirect("/"), response(OK, ""), response(OK, ""), response(OK, LOGIN_OK), response(OK, ""), redirect(CODE_URL));

        authenticator.logIn();

        ArgumentCaptor<MutableHttpRequest<?>> synergiaRequests = requestCaptor();
        verify(http, times(2)).synergia(synergiaRequests.capture(), any());
        assertThat(synergiaRequests.getAllValues().getLast().getUri()).hasToString("/loguj/portalRodzina?code=c%2Fd%3D&state=st");
        ArgumentCaptor<MutableHttpRequest<?>> apiRequests = requestCaptor();
        verify(http, times(6)).api(apiRequests.capture(), any());
        assertThat(apiRequests.getAllValues().getFirst().getUri()).hasToString("/OAuth/Authorization?client_id=46&response_type=code&scope=mydata&state=st");
    }

    @Test
    void fails_when_credentials_rejected() {
        stubSynergia(redirect(AUTHORIZATION_URL));
        stubApi(redirect("/"), response(OK, ""), response(OK, ""), response(OK, "errors"));

        assertThatThrownBy(() -> authenticator.logIn())
                .isInstanceOf(LibrusLoginException.class)
                .hasMessageContaining("errors")
                .hasMessageNotContaining("secret");
        verify(http, times(4)).api(any(), any());
    }

    @Test
    void fails_when_synergia_issues_no_token() {
        stubSynergia(redirect(AUTHORIZATION_URL), response(OK, ""));
        stubApi(redirect("/"), response(OK, ""), response(OK, ""), response(OK, LOGIN_OK), response(OK, ""), redirect(CODE_URL));

        assertThatThrownBy(() -> authenticator.logIn())
                .isInstanceOf(LibrusLoginException.class)
                .hasMessageContaining("oauth_token");
    }

    @Test
    void fails_when_synergia_does_not_redirect_to_authorization() {
        stubSynergia(response(OK, ""));

        assertThatThrownBy(() -> authenticator.logIn()).isInstanceOf(LibrusLoginException.class);
        verify(http, never()).api(any(), any());
    }

    private void stubApi(LibrusResponse first, LibrusResponse... next) {
        when(http.api(any(), any())).thenReturn(first, next);
    }

    private void stubSynergia(LibrusResponse first, LibrusResponse... next) {
        when(http.synergia(any(), any())).thenReturn(first, next);
    }

    private static LibrusResponse response(int status, String body, String... setCookies) {
        return new LibrusResponse(status, body, List.of(setCookies), Optional.empty());
    }

    private static LibrusResponse redirect(String location, String... setCookies) {
        return new LibrusResponse(FOUND, "", List.of(setCookies), Optional.of(location));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ArgumentCaptor<MutableHttpRequest<?>> requestCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(MutableHttpRequest.class);
    }
}
