package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.StoredItem;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalendarExporterTest {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 9);
    private static final LessonEvent TEST = event(10713784, EventCategory.TEST, "Unit 1");
    private static final LessonEvent QUIZ = event(10639335, EventCategory.QUIZ, "Rachunki");
    private static final LessonEvent OTHER = event(10684183, EventCategory.OTHER_INFORMATION, "Przynieść zeszyt");
    private static final TimetableLesson FIFTH_LESSON = new TimetableLesson(DAY, 5, LocalTime.of(11, 45), LocalTime.of(12, 30), "Historia",
            "Nowak Anna", Optional.empty());

    @Mock
    DataStore store;

    @Mock
    GoogleCalendarClient calendar;

    /** Marked events in the fake Google calendar: id to content hash. */
    private final Map<String, String> calendarEvents = new HashMap<>();
    private final Map<String, CalendarEvent> written = new HashMap<>();
    private CalendarExporter exporter;

    @BeforeEach
    void setUp() {
        CalendarProperties properties = new CalendarProperties(true, "calendar@group.calendar.google.com", "unused",
                List.of(EventCategory.TEST, EventCategory.QUIZ), "Europe/Warsaw");
        exporter = new CalendarExporter(store, calendar, properties, ObjectMapper.getDefault());
        lenient().when(store.items(DataKind.TIMETABLE)).thenReturn(List.of(stored(FIFTH_LESSON)));
        lenient().when(calendar.exportedEvents()).thenAnswer(call -> Map.copyOf(calendarEvents));
        lenient().doAnswer(call -> {
            CalendarEvent event = call.getArgument(0);
            calendarEvents.put(event.id(), event.extendedProperties().property(CalendarEvent.HASH_PROPERTY).orElseThrow());
            written.put(event.id(), event);
            return null;
        }).when(calendar).upsert(any());
        lenient().doAnswer(call -> calendarEvents.remove((String) call.getArgument(0))).when(calendar).delete(any());
    }

    @Test
    void exports_configured_categories_marked_as_own_with_lesson_hours() {
        stubSchedule(TEST, QUIZ, OTHER, new TeacherAbsence(3098711, DAY, "Nowak Anna", Optional.empty()));

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(2, 0, 0, 0));
        assertThat(calendarEvents).containsOnlyKeys("librus10713784", "librus10639335");
        CalendarEvent test = written.get("librus10713784");
        assertThat(test.start().dateTime()).isEqualTo("2026-10-09T11:45:00");
        assertThat(test.extendedProperties().property(CalendarEvent.SOURCE_PROPERTY)).contains(CalendarEvent.SOURCE);
    }

    @Test
    void skips_unchanged_events_on_next_run() {
        stubSchedule(TEST);
        exporter.export();

        assertThat(exporter.export()).isEqualTo(new ExportResult(0, 0, 1, 0));
    }

    @Test
    void rewrites_changed_event() {
        stubSchedule(TEST);
        exporter.export();
        stubSchedule(event(10713784, EventCategory.TEST, "Unit 1 i 2"));

        assertThat(exporter.export()).isEqualTo(new ExportResult(1, 0, 0, 0));
        assertThat(written.get("librus10713784").description()).startsWith("Unit 1 i 2");
    }

    @Test
    void deletes_events_removed_from_schedule() {
        stubSchedule(TEST, QUIZ);
        exporter.export();
        stubSchedule(TEST);

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(0, 1, 1, 0));
        verify(calendar).delete("librus10639335");
        assertThat(calendarEvents).containsOnlyKeys("librus10713784");
    }

    @Test
    void deletes_event_whose_category_is_no_longer_exported() {
        stubSchedule(TEST);
        exporter.export();
        stubSchedule(event(10713784, EventCategory.OTHER_INFORMATION, "Unit 1"));

        assertThat(exporter.export().removed()).isEqualTo(1);
        assertThat(calendarEvents).isEmpty();
    }

    @Test
    void deletes_own_events_left_from_earlier_exports() {
        calendarEvents.put("librus99999", "hash-of-old-export");
        stubSchedule(TEST);

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(1, 1, 0, 0));
        assertThat(calendarEvents).containsOnlyKeys("librus10713784");
    }

    @Test
    void retries_failed_export_on_next_run() {
        stubSchedule(TEST);
        doThrow(new IllegalStateException("Google down")).when(calendar).upsert(any());

        assertThat(exporter.export()).isEqualTo(new ExportResult(0, 0, 0, 1));
        assertThat(calendarEvents).isEmpty();
    }

    @Test
    void does_nothing_without_events() {
        stubSchedule();

        assertThat(exporter.export()).isEqualTo(new ExportResult(0, 0, 0, 0));
        verify(calendar, never()).upsert(any());
        verify(calendar, never()).delete(any());
    }

    private void stubSchedule(Record... entries) {
        when(store.items(DataKind.SCHEDULE)).thenReturn(Arrays.stream(entries).map(CalendarExporterTest::stored).toList());
    }

    private static StoredItem stored(Record model) {
        return new StoredItem("key", DataKind.SCHEDULE, "scope", ItemType.of(model), model, "hash", Instant.EPOCH, Instant.EPOCH);
    }

    private static LessonEvent event(long id, EventCategory category, String description) {
        return new LessonEvent(id, DAY, 5, Optional.empty(), Optional.of("Historia"), category, "Sprawdzian", "4b SP000", Optional.of("73"), "Nowak Anna",
                description, LocalDateTime.of(2026, 10, 2, 10, 3, 27));
    }
}
