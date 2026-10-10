package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.auth.LibrusAuthenticator;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.http.BrowserRequests;
import ddns.wadosm.librus.http.Cookies;
import ddns.wadosm.librus.http.LibrusHttp;
import ddns.wadosm.librus.http.LibrusResponse;
import ddns.wadosm.librus.session.LibrusSession;
import ddns.wadosm.librus.session.SessionStore;

import io.micronaut.http.MutableHttpRequest;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.function.Supplier;

import static ddns.wadosm.librus.http.BrowserRequests.FETCH_DEST_DOCUMENT;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_ORIGIN;

/**
 * Fetches synergia content using the stored session. Logs in only when there is no session or synergia rejects it,
 * so the server is not hit with a login on every fetch.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class LibrusConnector {

    static final String SYNERGIA_REFERER = "https://synergia.librus.pl/rodzic/index";

    private static final Set<Integer> SESSION_REJECTED_STATUSES = Set.of(401, 403);
    private static final String LOGIN_PAGE_PATH_FRAGMENT = "/loguj";

    private final LibrusHttp http;
    private final LibrusAuthenticator authenticator;
    private final SessionStore sessionStore;
    private final ObjectMapper objectMapper;

    public String fetchHtml(String pathAndQuery) {
        return fetch(() -> BrowserRequests.navigate(pathAndQuery, SYNERGIA_REFERER, FETCH_SITE_SAME_ORIGIN, FETCH_DEST_DOCUMENT));
    }

    public <T> T fetchJson(String pathAndQuery, Class<T> type) {
        String json = fetch(() -> BrowserRequests.xhrGet(pathAndQuery, SYNERGIA_REFERER));
        try {
            return objectMapper.readValue(json, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot parse JSON from " + pathAndQuery, e);
        }
    }

    // Synchronized so concurrent fetches with an expired session trigger a single login
    private synchronized String fetch(Supplier<MutableHttpRequest<?>> requestFactory) {
        LibrusSession session = sessionStore.load().orElseGet(this::logIn);
        LibrusResponse response = send(session, requestFactory);
        if (isSessionRejected(response)) {
            log.info("Librus session rejected (status {}), logging in again", response.status());
            response = send(logIn(), requestFactory);
            if (isSessionRejected(response)) {
                throw new LibrusLoginException("Fresh session rejected, status " + response.status());
            }
        }
        return response.body();
    }

    // Requests are built per attempt: the client mutates them (Cookie header), so they cannot be resent
    private LibrusResponse send(LibrusSession session, Supplier<MutableHttpRequest<?>> requestFactory) {
        LibrusResponse response = http.synergia(requestFactory.get(), session.synergia());
        Cookies updatedCookies = session.synergia().with(response.setCookies());
        if (!updatedCookies.equals(session.synergia())) {
            sessionStore.save(session.withSynergia(updatedCookies));
        }
        return response;
    }

    private LibrusSession logIn() {
        LibrusSession session = authenticator.logIn();
        sessionStore.save(session);
        return session;
    }

    private static boolean isSessionRejected(LibrusResponse response) {
        return SESSION_REJECTED_STATUSES.contains(response.status())
                || response.location().filter(location -> location.contains(LOGIN_PAGE_PATH_FRAGMENT)).isPresent();
    }
}
