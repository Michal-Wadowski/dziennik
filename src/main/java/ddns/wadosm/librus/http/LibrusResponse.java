package ddns.wadosm.librus.http;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpResponse;

import java.util.List;
import java.util.Optional;

public record LibrusResponse(int status, String body, List<String> setCookies, Optional<String> location) {

    static LibrusResponse of(HttpResponse<?> response) {
        return new LibrusResponse(
                response.code(),
                response.getBody(String.class).orElse(""),
                response.getHeaders().getAll(HttpHeaders.SET_COOKIE),
                response.getHeaders().findFirst(HttpHeaders.LOCATION));
    }
}
