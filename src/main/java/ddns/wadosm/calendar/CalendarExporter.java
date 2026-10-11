package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.Hashes;
import io.micronaut.context.annotation.Requires;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Exports schedule events of the configured categories from the store to Google Calendar: new and changed events are
 * written, events gone from the schedule are deleted. Only successful calls update the export state, so failures are
 * retried on the next run.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class CalendarExporter {

    private static final String DATA = "data";
    private static final String TYPE = "type";

    private final DataStore store;
    private final ExportStateStore state;
    private final GoogleCalendarClient calendar;
    private final CalendarProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ExportResult export() {
        Map<Integer, TimeRange> lessonHours = lessonHours();
        Map<String, CalendarEvent> wanted = stored(DataKind.SCHEDULE, LessonEvent.class).stream()
                .filter(event -> properties.categories().contains(event.category()))
                .map(event -> CalendarEvents.from(event, lessonHours, properties.timeZone()))
                .collect(Collectors.toMap(CalendarEvent::id, Function.identity(), (first, duplicate) -> first, LinkedHashMap::new));
        Map<String, String> exported = state.exportedHashes();

        int written = 0;
        int unchanged = 0;
        int failed = 0;
        for (CalendarEvent event : wanted.values()) {
            String hash = Hashes.sha256(json(event));
            if (hash.equals(exported.get(event.id()))) {
                unchanged++;
            } else if (attempt(event.id(), () -> {
                calendar.upsert(event);
                state.exported(event.id(), hash, Instant.now(clock));
            })) {
                written++;
            } else {
                failed++;
            }
        }
        Set<String> gone = exported.keySet().stream().filter(id -> !wanted.containsKey(id)).collect(Collectors.toSet());
        int removed = 0;
        for (String eventId : gone) {
            if (attempt(eventId, () -> {
                calendar.delete(eventId);
                state.removed(eventId);
            })) {
                removed++;
            } else {
                failed++;
            }
        }
        ExportResult result = new ExportResult(written, removed, unchanged, failed);
        log.info("Calendar export finished: {}", result);
        return result;
    }

    // Lesson numbers have fixed hours, so any stored timetable week tells them
    private Map<Integer, TimeRange> lessonHours() {
        return stored(DataKind.TIMETABLE, TimetableLesson.class).stream()
                .collect(Collectors.toMap(TimetableLesson::lessonNumber, lesson -> new TimeRange(lesson.from(), lesson.to()),
                        (first, other) -> first));
    }

    private <T> List<T> stored(DataKind kind, Class<T> type) {
        return store.items(kind).stream()
                .filter(item -> type.getSimpleName().equals(item.get(TYPE)))
                .map(item -> read(item.get(DATA), type))
                .toList();
    }

    private <T> T read(Object data, Class<T> type) {
        try {
            return objectMapper.readValue(objectMapper.writeValueAsString(data), type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read stored " + type.getSimpleName(), e);
        }
    }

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
