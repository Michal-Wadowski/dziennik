package ddns.wadosm.web;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The web app is served by the application itself; a running server is needed to check static resource routing.
 */
@MicronautTest
class WebAppTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void serves_index_page_at_root() {
        HttpResponse<String> response = client.toBlocking().exchange(HttpRequest.GET("/"), String.class);

        assertThat(response.code()).isEqualTo(200);
        assertThat(response.body()).contains("<title>Dziennik</title>", "js/app.js");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/css/app.css", "/js/app.js", "/js/api.js", "/js/dom.js", "/js/views/schedule.js", "/js/views/timetable.js",
            "/js/views/timeline.js", "/js/views/grades.js", "/js/views/attendance.js", "/js/views/announcements.js", "/js/views/inbox.js", "/js/search.js"})
    void serves_app_resources(String path) {
        HttpResponse<String> response = client.toBlocking().exchange(HttpRequest.GET(path), String.class);

        assertThat(response.code()).isEqualTo(200);
        assertThat(response.body()).isNotBlank();
    }
}
