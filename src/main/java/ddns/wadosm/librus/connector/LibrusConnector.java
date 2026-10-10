package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.auth.LibrusAuthenticator;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.auth.MessagesLogon;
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
import java.util.SequencedMap;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static ddns.wadosm.librus.http.BrowserRequests.FETCH_DEST_DOCUMENT;
import static ddns.wadosm.librus.http.BrowserRequests.FETCH_SITE_SAME_ORIGIN;

/**
 * Fetches content using the stored session. A host session is (re)opened only when missing or rejected,
 * so the server is not hit with a login on every fetch: synergia by a full login, messages by a hop from synergia.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class LibrusConnector {

    static final String SYNERGIA_ORIGIN = "https://synergia.librus.pl";
    static final String SYNERGIA_REFERER = SYNERGIA_ORIGIN + "/rodzic/index";
    static final String MESSAGES_REFERER = "https://wiadomosci.librus.pl/nowy/inbox";

    private static final Set<Integer> SESSION_REJECTED_STATUSES = Set.of(401, 403);
    private static final String LOGIN_PAGE_PATH_FRAGMENT = "/loguj";
    private static final String ACCESS_DENIED_HEADING = ">Brak dostępu</h2>";

    private final LibrusHttp http;
    private final LibrusAuthenticator authenticator;
    private final MessagesLogon messagesLogon;
    private final SessionStore sessionStore;
    private final ObjectMapper objectMapper;

    public String fetchHtml(String pathAndQuery) {
        return fetch(synergia(), () -> BrowserRequests.navigate(pathAndQuery, SYNERGIA_REFERER, FETCH_SITE_SAME_ORIGIN, FETCH_DEST_DOCUMENT));
    }

    /**
     * Submits a form of a synergia page (posted back to the page itself) and returns the resulting HTML.
     * Fields are URL-encoded in the given order.
     */
    public String submitForm(String path, SequencedMap<String, String> fields) {
        String formBody = BrowserRequests.formBody(fields);
        return fetch(synergia(), () -> BrowserRequests.navigatePostForm(path, formBody, SYNERGIA_ORIGIN, SYNERGIA_ORIGIN + path));
    }

    public <T> T fetchJson(String pathAndQuery, Class<T> type) {
        return parse(pathAndQuery, fetch(synergia(), () -> BrowserRequests.xhrGet(pathAndQuery, SYNERGIA_REFERER)), type);
    }

    public <T> T fetchMessagesJson(String pathAndQuery, Class<T> type) {
        return parse(pathAndQuery, fetchMessages(pathAndQuery), type);
    }

    /**
     * Raw JSON of a messages API call, for parsers that map it to a model.
     */
    public String fetchMessages(String pathAndQuery) {
        return fetch(messages(), () -> BrowserRequests.apiGet(pathAndQuery, MESSAGES_REFERER));
    }

    // Synchronized so concurrent fetches with an expired session trigger a single login
    private synchronized String fetch(Host host, Supplier<MutableHttpRequest<?>> requestFactory) {
        LibrusSession session = sessionStore.load().orElseGet(this::logIn);
        if (host.cookies().apply(session).isEmpty()) {
            session = host.open().apply(session);
        }
        LibrusResponse response = send(host, session, requestFactory);
        if (isSessionRejected(response)) {
            log.info("Librus {} session rejected (status {}), opening it again", host.name(), response.status());
            response = send(host, host.open().apply(session), requestFactory);
            if (isSessionRejected(response)) {
                throw new LibrusLoginException("Fresh " + host.name() + " session rejected, status " + response.status());
            }
        }
        return response.body();
    }

    // Requests are built per attempt: the client mutates them (Cookie header), so they cannot be resent
    private LibrusResponse send(Host host, LibrusSession session, Supplier<MutableHttpRequest<?>> requestFactory) {
        Cookies cookies = host.cookies().apply(session);
        LibrusResponse response = host.transport().apply(requestFactory.get(), cookies);
        Cookies updatedCookies = cookies.with(response.setCookies());
        if (!updatedCookies.equals(cookies)) {
            sessionStore.save(host.withCookies().apply(session, updatedCookies));
        }
        return response;
    }

    private LibrusSession logIn() {
        LibrusSession session = authenticator.logIn();
        sessionStore.save(session);
        return session;
    }

    private LibrusSession openMessages(LibrusSession session) {
        LibrusSession opened = messagesLogon.open(session)
                .or(() -> messagesLogon.open(logIn()))
                .orElseThrow(() -> new LibrusLoginException("Fresh session cannot open messages"));
        sessionStore.save(opened);
        return opened;
    }

    private Host synergia() {
        return new Host("synergia", LibrusSession::synergia, LibrusSession::withSynergia, http::synergia, ignored -> logIn());
    }

    private Host messages() {
        return new Host("messages", LibrusSession::wiadomosci, LibrusSession::withWiadomosci, http::wiadomosci, this::openMessages);
    }

    private <T> T parse(String pathAndQuery, String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot parse JSON from " + pathAndQuery, e);
        }
    }

    // An expired synergia session is answered with 200 and an access denied page, not with an error status
    private static boolean isSessionRejected(LibrusResponse response) {
        return SESSION_REJECTED_STATUSES.contains(response.status())
                || response.location().filter(location -> location.contains(LOGIN_PAGE_PATH_FRAGMENT)).isPresent()
                || response.body().contains(ACCESS_DENIED_HEADING);
    }

    private record Host(String name,
                        Function<LibrusSession, Cookies> cookies,
                        BiFunction<LibrusSession, Cookies, LibrusSession> withCookies,
                        BiFunction<MutableHttpRequest<?>, Cookies, LibrusResponse> transport,
                        UnaryOperator<LibrusSession> open) {
    }
}
