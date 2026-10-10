package ddns.wadosm.librus.auth;

import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import static ddns.wadosm.librus.http.BrowserRequests.FETCH_DEST_DOCUMENT;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_ORIGIN;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_SITE;
import static ddns.wadosm.librus.http.BrowserRequests.navigate;
import static ddns.wadosm.librus.http.BrowserRequests.pathAndQuery;

/**
 * Opens a wiadomosci (messages) session from a logged-in synergia session: synergia redirects to a one-time
 * MultiDomainLogon token URL on wiadomosci, which sets the wiadomosci session cookie.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class MessagesLogon {

    static final String SYNERGIA_MESSAGES_PATH = "/wiadomosci3";
    static final String SESSION_COOKIE = "DZIENNIKSID";

    private static final String SYNERGIA_REFERER = "https://synergia.librus.pl/rodzic/index";
    private static final String SYNERGIA_SITE_REFERER = "https://synergia.librus.pl/";
    private static final String MULTI_DOMAIN_LOGON_PATH_FRAGMENT = "/MultiDomainLogon/";

    private final LibrusHttp http;

    /**
     * @return session with wiadomosci cookies, or empty when synergia rejects the session and a new login is needed
     */
    public Optional<LibrusSession> open(LibrusSession session) {
        LibrusResponse synergiaResponse = http.synergia(
                navigate(SYNERGIA_MESSAGES_PATH, SYNERGIA_REFERER, FETCH_SITE_SAME_ORIGIN, FETCH_DEST_DOCUMENT), session.synergia());
        Optional<String> logonUrl = synergiaResponse.location().filter(location -> location.contains(MULTI_DOMAIN_LOGON_PATH_FRAGMENT));
        if (logonUrl.isEmpty()) {
            log.info("Synergia did not hand over to messages (status {}), session rejected", synergiaResponse.status());
            return Optional.empty();
        }
        LibrusResponse logonResponse = http.wiadomosci(
                navigate(pathAndQuery(logonUrl.get()), SYNERGIA_SITE_REFERER, FETCH_SITE_SAME_SITE, FETCH_DEST_DOCUMENT), Cookies.empty());
        Cookies wiadomosciCookies = Cookies.empty().with(logonResponse.setCookies());
        if (!wiadomosciCookies.contains(SESSION_COOKIE)) {
            throw new LibrusLoginException("Messages logon did not set " + SESSION_COOKIE + ", status " + logonResponse.status());
        }
        log.info("Opened Librus messages session");
        return Optional.of(session
                .withSynergia(session.synergia().with(synergiaResponse.setCookies()))
                .withWiadomosci(wiadomosciCookies));
    }
}
