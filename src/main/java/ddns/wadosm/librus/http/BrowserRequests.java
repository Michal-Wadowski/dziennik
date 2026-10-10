package ddns.wadosm.librus.http;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpRequest;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds requests looking like the ones Firefox sends, since Librus is a browser-only service.
 */
public final class BrowserRequests {

    public static final String FETCH_SITE_SAME_ORIGIN = "same-origin";
    public static final String FETCH_SITE_SAME_SITE = "same-site";
    public static final String FETCH_DEST_IFRAME = "iframe";
    public static final String FETCH_DEST_DOCUMENT = "document";

    private static final String USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:146.0) Gecko/20100101 Firefox/146.0";
    private static final String ACCEPT_LANGUAGE = "en-US,en;q=0.7,pl;q=0.3";
    private static final String ACCEPT_HTML = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";
    public static final String ACCEPT_JSON = "application/json, text/javascript, */*; q=0.01";
    private static final String ACCEPT_API_JSON = "application/json, text/plain, */*";
    private static final String JSON_CONTENT_TYPE = "application/json";
    private static final String FORM_CONTENT_TYPE = "application/x-www-form-urlencoded; charset=UTF-8";

    private BrowserRequests() {
    }

    public static MutableHttpRequest<?> navigate(String pathAndQuery, String referer, String fetchSite, String fetchDest) {
        return browser(HttpRequest.GET(pathAndQuery))
                .header(HttpHeaders.ACCEPT, ACCEPT_HTML)
                .header(HttpHeaders.REFERER, referer)
                .header("Sec-GPC", "1")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", fetchDest)
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", fetchSite)
                .header("Sec-Fetch-User", "?1");
    }

    // Regular (non-AJAX) form submission, which navigates to the response page
    public static MutableHttpRequest<String> navigatePostForm(String path, String body, String origin, String referer) {
        return browser(HttpRequest.POST(path, body))
                .header(HttpHeaders.ACCEPT, ACCEPT_HTML)
                .header(HttpHeaders.CONTENT_TYPE, FORM_CONTENT_TYPE)
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.REFERER, referer)
                .header("Sec-GPC", "1")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", FETCH_DEST_DOCUMENT)
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", FETCH_SITE_SAME_ORIGIN)
                .header("Sec-Fetch-User", "?1");
    }

    public static MutableHttpRequest<?> xhrGet(String pathAndQuery, String referer) {
        return xhr(HttpRequest.GET(pathAndQuery), referer)
                .header(HttpHeaders.ACCEPT, ACCEPT_JSON);
    }

    // JSON API call of a single-page app (axios), as opposed to jQuery-style xhrGet
    public static MutableHttpRequest<?> apiGet(String pathAndQuery, String referer) {
        return browser(HttpRequest.GET(pathAndQuery))
                .header(HttpHeaders.ACCEPT, ACCEPT_API_JSON)
                .header(HttpHeaders.CONTENT_TYPE, JSON_CONTENT_TYPE)
                .header(HttpHeaders.REFERER, referer)
                .header("Sec-Fetch-Dest", "empty")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-Fetch-Site", FETCH_SITE_SAME_ORIGIN);
    }

    public static MutableHttpRequest<String> xhrPostForm(String path, String body, String origin, String referer) {
        return xhr(HttpRequest.POST(path, body), referer)
                .header(HttpHeaders.CONTENT_TYPE, FORM_CONTENT_TYPE)
                .header(HttpHeaders.ORIGIN, origin);
    }

    @SafeVarargs
    public static String formBody(Map.Entry<String, String>... fields) {
        return formBody(Stream.of(fields));
    }

    public static String formBody(SequencedMap<String, String> fields) {
        return formBody(fields.entrySet().stream());
    }

    private static String formBody(Stream<Map.Entry<String, String>> fields) {
        return fields
                .map(field -> urlEncode(field.getKey()) + "=" + urlEncode(field.getValue()))
                .collect(Collectors.joining("&"));
    }

    // Keeps the raw (still encoded) query, so e.g. an OAuth code is passed on exactly as the server issued it
    public static String pathAndQuery(String url) {
        URI uri = URI.create(url);
        return Optional.ofNullable(uri.getRawQuery())
                .map(query -> uri.getRawPath() + "?" + query)
                .orElse(uri.getRawPath());
    }

    private static <T> MutableHttpRequest<T> browser(MutableHttpRequest<T> request) {
        return request
                .header(HttpHeaders.USER_AGENT, USER_AGENT)
                .header(HttpHeaders.ACCEPT_LANGUAGE, ACCEPT_LANGUAGE);
    }

    private static <T> MutableHttpRequest<T> xhr(MutableHttpRequest<T> request, String referer) {
        return browser(request)
                .header(HttpHeaders.REFERER, referer)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Sec-Fetch-Dest", "empty")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-Fetch-Site", FETCH_SITE_SAME_ORIGIN);
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
