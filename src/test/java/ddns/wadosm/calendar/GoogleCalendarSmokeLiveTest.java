package ddns.wadosm.calendar;

import io.micronaut.context.annotation.Property;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Smoke test of the Google Calendar integration: authenticates with the service account and creates, lists, updates and
 * deletes one clearly labelled dummy event, marked like exported events. No Librus data is exported.
 */
@Slf4j
@Tag("live")
@MicronautTest(propertySources = "file:.librus/secrets.yml")
@Property(name = "dziennik.calendar.enabled", value = "true")
class GoogleCalendarSmokeLiveTest {

    private static final String SMOKE_ID_PREFIX = "librussmoke";

    @Inject
    GoogleCalendarClient calendar;

    @Test
    void creates_updates_and_deletes_dummy_event() {
        String id = SMOKE_ID_PREFIX + Instant.now().getEpochSecond();
        LocalDate today = LocalDate.now();
        CalendarEvent event = dummy(id, today, "Dziennik smoke test - safe to delete").exported("hash-1");
        try {
            assertThatCode(() -> calendar.upsert(event)).doesNotThrowAnyException();
            assertThat(calendar.exportedEvents()).containsEntry(id, "hash-1");
            assertThatCode(() -> calendar.upsert(dummy(id, today, "Dziennik smoke test (updated) - safe to delete").exported("hash-2")))
                    .doesNotThrowAnyException();
            assertThat(calendar.exportedEvents()).containsEntry(id, "hash-2");
        } finally {
            calendar.delete(id);
        }
        assertThat(calendar.exportedEvents()).as("deleted events are not listed").doesNotContainKey(id);
        assertThatCode(() -> calendar.delete(id)).as("deleting again is ignored").doesNotThrowAnyException();
        log.info("Smoke event {} created, updated and deleted", id);
    }

    private static CalendarEvent dummy(String id, LocalDate day, String summary) {
        return new CalendarEvent(id, summary, "Created by GoogleCalendarSmokeLiveTest", null,
                CalendarEvent.EventTime.allDay(day.toString()), CalendarEvent.EventTime.allDay(day.plusDays(1).toString()),
                CalendarEvent.CONFIRMED, null);
    }
}
