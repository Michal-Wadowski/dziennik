package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.Hashes;
import ddns.wadosm.store.LessonHours;
import io.micronaut.context.annotation.Requires;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Exports schedule events of the configured categories from the store to Google Calendar. The calendar itself is the
 * record of what was exported: exported events carry a private marker and the hash of their content. Each run writes
 * new and changed events and deletes marked events that are no longer wanted (removed from Librus, or not in an exported
 * category any more). Events added to the calendar by hand have no marker and are never touched. Failed calls are
 * retried on the next run.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class CalendarExporter {

    private final DataStore store;
    private final GoogleCalendarClient calendar;
    private final CalendarProperties properties;
    private final ObjectMapper objectMapper;

    public ExportResult export() {
        Map<Integer, TimeRange> lessonHours = LessonHours.from(store);
        Map<String, CalendarEvent> wanted = stored(DataKind.SCHEDULE, LessonEvent.class).stream()
                .filter(event -> properties.categories().contains(event.category()))
                .map(event -> CalendarEvents.from(event, lessonHours, properties.timeZone()))
                .collect(Collectors.toMap(CalendarEvent::id, Function.identity(), (first, duplicate) -> first, LinkedHashMap::new));
        Map<String, String> exported = calendar.exportedEvents();

        int written = 0;
        int unchanged = 0;
        int failed = 0;
        for (CalendarEvent event : wanted.values()) {
            String hash = Hashes.sha256(json(event));
            if (hash.equals(exported.get(event.id()))) {
                unchanged++;
            } else if (attempt(event.id(), () -> calendar.upsert(event.exported(hash)))) {
                written++;
            } else {
                failed++;
            }
        }
        Set<String> gone = exported.keySet().stream().filter(id -> !wanted.containsKey(id)).collect(Collectors.toSet());
        int removed = 0;
        for (String eventId : gone) {
            if (attempt(eventId, () -> calendar.delete(eventId))) {
                removed++;
            } else {
                failed++;
            }
        }
        ExportResult result = new ExportResult(written, removed, unchanged, failed);
        log.info("Calendar export finished: {}", result);
        return result;
    }

    private <T extends Record> List<T> stored(DataKind kind, Class<T> type) {
        return store.items(kind).stream()
                .flatMap(item -> item.data(type).stream())
                .toList();
    }

    // Hash of the content without the export marker, which itself holds the hash
    private String json(CalendarEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean attempt(String eventId, Runnable call) {
        try {
            call.run();
            return true;
        } catch (RuntimeException e) {
            log.warn("Calendar export of {} failed, will retry on next run", eventId, e);
            return false;
        }
    }
}
