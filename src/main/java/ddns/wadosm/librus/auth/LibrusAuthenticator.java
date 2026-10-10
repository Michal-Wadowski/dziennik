package ddns.wadosm.librus.auth;

import ddns.wadosm.librus.http.BrowserRequests;
import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.MutableHttpRequest;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.function.BiFunction;

import static ddns.wadosm.librus.http.BrowserRequests.FETCH_DEST_IFRAME;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_ORIGIN;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_SITE;
import static ddns.wadosm.librus.http.BrowserRequests.formBody;
import static ddns.wadosm.librus.http.BrowserRequests.navigate;
import static ddns.wadosm.librus.http.BrowserRequests.pathAndQuery;
import static ddns.wadosm.librus.http.BrowserRequests.xhrPostForm;

/**
 * Replays the browser OAuth login: synergia issues an oauth_state and redirects to api.librus.pl, where the user logs in;
 * the granted code is then exchanged by synergia for an oauth_token cookie.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class LibrusAuthenticator {

    static final String API_ORIGIN = "https://api.librus.pl";
    static final String PORTAL_REFERER = "https://portal.librus.pl/";
    static final String SYNERGIA_LOGIN_PATH = "/loguj/portalRodzina";
    static final String AUTHORIZATION_PATH = "/OAuth/Authorization?client_id=46";
    static final String CAPTCHA_PATH = "/OAuth/Captcha";
    static final String PERFORM_LOGIN_PATH = "/OAuth/Authorization/PerformLogin?client_id=46";
    static final String GRANT_PATH = "/OAuth/Authorization/Grant?client_id=46";
    static final String OAUTH_TOKEN_COOKIE = "oauth_token";

    private static final String API_REFERER = API_ORIGIN + "/";
    private static final String AUTHORIZATION_REFERER = API_ORIGIN + AUTHORIZATION_PATH;
    private static final String LOGIN_OK_STATUS = "\"status\":\"ok\"";
    private static final String BANER = "DBFMGEIMIKDDMELLKE_EKMEJFHEEFLJG";

    private final LibrusHttp http;
    private final CredentialsSource credentialsSource;
    private final Clock clock;

    public LibrusSession logIn() {
        Credentials credentials = credentialsSource.credentials();
        log.info("Logging in to Librus as {}", credentials.username());
        Step synergiaStart = synergia(navigate(SYNERGIA_LOGIN_PATH, PORTAL_REFERER, FETCH_SITE_SAME_SITE, FETCH_DEST_IFRAME), Cookies.empty());
        Step authorization = api(navigate(pathAndQuery(location(synergiaStart)), PORTAL_REFERER, FETCH_SITE_SAME_SITE, FETCH_DEST_IFRAME), Cookies.empty());
        Step loginPage = api(navigate(AUTHORIZATION_PATH, PORTAL_REFERER, FETCH_SITE_SAME_SITE, FETCH_DEST_IFRAME), authorization.cookies());
        Step captcha = api(captchaRequest(credentials.username()), loginPage.cookies());
        Step login = api(loginRequest(credentials), captcha.cookies());
        requireLoggedIn(login);
        Step performLogin = api(navigate(PERFORM_LOGIN_PATH, AUTHORIZATION_REFERER, FETCH_SITE_SAME_ORIGIN, FETCH_DEST_IFRAME), login.cookies());
        Step grant = api(navigate(GRANT_PATH, AUTHORIZATION_REFERER, FETCH_SITE_SAME_ORIGIN, FETCH_DEST_IFRAME), performLogin.cookies());
        Step token = synergia(navigate(pathAndQuery(location(grant)), API_REFERER, FETCH_SITE_SAME_SITE, FETCH_DEST_IFRAME), synergiaStart.cookies());
        requireToken(token);
        log.info("Logged in to Librus");
        return new LibrusSession(grant.cookies(), token.cookies(), Cookies.empty(), Instant.now(clock));
    }

    private MutableHttpRequest<String> captchaRequest(String username) {
        String body = formBody(
                Map.entry("username", username),
                Map.entry("is_needed", "1"));
        return xhrPostForm(CAPTCHA_PATH, body, API_ORIGIN, AUTHORIZATION_REFERER)
                .header(HttpHeaders.ACCEPT, "*/*");
    }

    private MutableHttpRequest<String> loginRequest(Credentials credentials) {
        String body = formBody(
                Map.entry("action", "login"),
                Map.entry("login", credentials.username()),
                Map.entry("pass", credentials.password()));
        return xhrPostForm(AUTHORIZATION_PATH, body, API_ORIGIN, AUTHORIZATION_REFERER)
                .header(HttpHeaders.ACCEPT, BrowserRequests.ACCEPT_JSON)
                .header("x-baner", BANER);
    }

    private Step api(MutableHttpRequest<?> request, Cookies cookies) {
        return step(http::api, request, cookies);
    }

    private Step synergia(MutableHttpRequest<?> request, Cookies cookies) {
        return step(http::synergia, request, cookies);
    }

    private static Step step(BiFunction<MutableHttpRequest<?>, Cookies, LibrusResponse> host, MutableHttpRequest<?> request, Cookies cookies) {
        LibrusResponse response = host.apply(request, cookies);
        return new Step(response, cookies.with(response.setCookies()));
    }

    private static String location(Step step) {
        return step.response().location()
                .orElseThrow(() -> new LibrusLoginException("Expected redirect, got " + step.response().status()));
    }

    private static void requireLoggedIn(Step login) {
        if (!login.response().body().contains(LOGIN_OK_STATUS)) {
            throw new LibrusLoginException("Login rejected: " + login.response().body());
        }
    }

    private static void requireToken(Step token) {
        if (!token.cookies().contains(OAUTH_TOKEN_COOKIE)) {
            throw new LibrusLoginException("Synergia did not issue " + OAUTH_TOKEN_COOKIE + ", status " + token.response().status());
        }
    }

    private record Step(LibrusResponse response, Cookies cookies) {
    }
}
