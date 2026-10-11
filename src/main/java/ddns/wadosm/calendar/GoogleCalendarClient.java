package ddns.wadosm.calendar;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.micronaut.context.annotation.Requires;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Writes events of one Google calendar through the Calendar REST API.
 */
@Slf4j
@Singleton
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class GoogleCalendarClient {

    private static final String EVENTS_PATH = "/calendar/v3/calendars/%s/events";
    private static final String EXPORTED_EVENTS_QUERY = "?showDeleted=false&maxResults=2500&privateExtendedProperty="
            + URLEncoder.encode(CalendarEvent.SOURCE_PROPERTY + "=" + CalendarEvent.SOURCE, StandardCharsets.UTF_8);
    private static final String PAGE_TOKEN = "&pageToken=";
    private static final Set<HttpStatus> ALREADY_GONE = Set.of(HttpStatus.NOT_FOUND, HttpStatus.GONE);

    private final HttpClient calendar;
    private final GoogleAccessTokens tokens;
    private final String eventsPath;

    public GoogleCalendarClient(@Client(id = "google-calendar") HttpClient calendar, GoogleAccessTokens tokens, CalendarProperties properties) {
        this.calendar = calendar;
        this.tokens = tokens;
        this.eventsPath = EVENTS_PATH.formatted(URLEncoder.encode(properties.calendarId(), StandardCharsets.UTF_8));
    }

    /**
     * Inserts the event, or replaces it when its id exists - also when it was deleted before, which Google keeps as
     * a cancelled event that only an update with status "confirmed" brings back.
     */
    public void upsert(CalendarEvent event) {
        try {
            send(HttpRequest.POST(eventsPath, event));
        } catch (HttpClientResponseException e) {
            if (e.getStatus() != HttpStatus.CONFLICT) {
                throw e;
            }
            send(HttpRequest.PUT(eventsPath + "/" + event.id(), event));
        }
    }

    /**
     * Events written by the export (by their private source property), with the content hash each was written with.
     */
    public Map<String, String> exportedEvents() {
        Map<String, String> exported = new LinkedHashMap<>();
        Optional<String> pageToken = Optional.empty();
        do {
            String query = EXPORTED_EVENTS_QUERY + pageToken.map(token -> PAGE_TOKEN + URLEncoder.encode(token, StandardCharsets.UTF_8)).orElse("");
            EventsPage page = calendar.toBlocking().retrieve(HttpRequest.GET(eventsPath + query).bearerAuth(tokens.token()), EventsPage.class);
            Optional.ofNullable(page.items()).orElseGet(List::of).forEach(event -> exported.put(event.id(),
                    Optional.ofNullable(event.extendedProperties()).flatMap(properties -> properties.property(CalendarEvent.HASH_PROPERTY))
                            .orElse("")));
            pageToken = Optional.ofNullable(page.nextPageToken());
        } while (pageToken.isPresent());
        return exported;
    }

    public void delete(String eventId) {
        try {
            send(HttpRequest.DELETE(eventsPath + "/" + eventId));
        } catch (HttpClientResponseException e) {
            if (!ALREADY_GONE.contains(e.getStatus())) {
                throw e;
            }
            log.debug("Calendar event {} already gone", eventId);
        }
    }

    private void send(MutableHttpRequest<?> request) {
        calendar.toBlocking().exchange(request.bearerAuth(tokens.token()));
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record EventsPage(@Nullable List<ListedEvent> items, @Nullable String nextPageToken) {
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ListedEvent(String id, @Nullable CalendarEvent.ExtendedProperties extendedProperties) {
    }
}
