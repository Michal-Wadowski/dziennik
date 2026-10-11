package ddns.wadosm.calendar;

import io.micronaut.context.annotation.Requires;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Writes events of one Google calendar through the Calendar REST API.
 */
@Slf4j
@Singleton
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class GoogleCalendarClient {

    private static final String EVENTS_PATH = "/calendar/v3/calendars/%s/events";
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
}
