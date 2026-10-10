package ddns.wadosm.librus.http;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

/**
 * Raw transport to Librus hosts. Non-2xx responses are returned instead of thrown, because redirects and
 * error statuses are meaningful steps of the login flow. Request bodies are never logged - they hold the password.
 */
@Slf4j
@Singleton
public class LibrusHttp {

    private final HttpClient api;
    private final HttpClient synergia;
    private final HttpClient wiadomosci;

    public LibrusHttp(@Client(id = "librus-api") HttpClient api,
                      @Client(id = "librus-synergia") HttpClient synergia,
                      @Client(id = "librus-wiadomosci") HttpClient wiadomosci) {
        this.api = api;
        this.synergia = synergia;
        this.wiadomosci = wiadomosci;
    }

    public LibrusResponse api(MutableHttpRequest<?> request, Cookies cookies) {
        return send(api, request, cookies);
    }

    public LibrusResponse synergia(MutableHttpRequest<?> request, Cookies cookies) {
        return send(synergia, request, cookies);
    }

    public LibrusResponse wiadomosci(MutableHttpRequest<?> request, Cookies cookies) {
        return send(wiadomosci, request, cookies);
    }

    private static LibrusResponse send(HttpClient client, MutableHttpRequest<?> request, Cookies cookies) {
        cookies.header().ifPresent(header -> request.header(HttpHeaders.COOKIE, header));
        LibrusResponse response = exchange(client, request);
        log.debug("{} {} -> {}", request.getMethod(), request.getUri(), response.status());
        log.trace("Set-Cookie: {}, Location: {}, Body: {}", response.setCookies(), response.location(), response.body());
        return response;
    }

    private static LibrusResponse exchange(HttpClient client, MutableHttpRequest<?> request) {
        try {
            return LibrusResponse.of(client.toBlocking().exchange(request, String.class));
        } catch (HttpClientResponseException e) {
            return LibrusResponse.of(e.getResponse());
        }
    }
}
