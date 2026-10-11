package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

    private final ObjectMapper objectMapper = ObjectMapper.getDefault();
    private final InMemoryExportState state = new InMemoryExportState();
    private CalendarExporter exporter;

    @BeforeEach
    void setUp() {
        CalendarProperties properties = new CalendarProperties(true, "calendar@group.calendar.google.com", "unused",
                List.of(EventCategory.TEST, EventCategory.QUIZ), "Europe/Warsaw");
        exporter = new CalendarExporter(store, state, calendar, properties, objectMapper,
                Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC));
        when(store.items(DataKind.TIMETABLE)).thenReturn(List.of(stored(FIFTH_LESSON)));
    }

    @Test
    void exports_only_configured_categories_with_lesson_hours() {
        stubSchedule(TEST, QUIZ, OTHER, new TeacherAbsence(3098711, DAY, "Nowak Anna", Optional.empty()));

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(2, 0, 0, 0));
        ArgumentCaptor<CalendarEvent> exported = ArgumentCaptor.forClass(CalendarEvent.class);
        verify(calendar, times(2)).upsert(exported.capture());
        assertThat(exported.getAllValues()).extracting(CalendarEvent::id).containsExactly("librus10713784", "librus10639335");
        assertThat(exported.getValue().start().dateTime()).isEqualTo("2026-10-09T11:45:00");
        assertThat(state.exportedHashes()).containsOnlyKeys("librus10713784", "librus10639335");
    }

    @Test
    void skips_unchanged_events_on_next_run() {
        stubSchedule(TEST);
        exporter.export();

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(0, 0, 1, 0));
        verify(calendar, times(1)).upsert(any());
    }

    @Test
    void rewrites_changed_event() {
        stubSchedule(TEST);
        exporter.export();
        stubSchedule(event(10713784, EventCategory.TEST, "Unit 1 i 2"));

        assertThat(exporter.export()).isEqualTo(new ExportResult(1, 0, 0, 0));
    }

    @Test
    void deletes_events_gone_from_schedule() {
        stubSchedule(TEST, QUIZ);
        exporter.export();
        stubSchedule(TEST);

        ExportResult result = exporter.export();

        assertThat(result).isEqualTo(new ExportResult(0, 1, 1, 0));
        verify(calendar).delete("librus10639335");
        assertThat(state.exportedHashes()).containsOnlyKeys("librus10713784");
    }

    @Test
    void retries_failed_export_on_next_run() {
        stubSchedule(TEST);
        doThrow(new IllegalStateException("Google down")).when(calendar).upsert(any());

        assertThat(exporter.export()).isEqualTo(new ExportResult(0, 0, 0, 1));
        assertThat(state.exportedHashes()).isEmpty();
    }

    @Test
    void does_nothing_without_events() {
        stubSchedule();

        assertThat(exporter.export()).isEqualTo(new ExportResult(0, 0, 0, 0));
        verify(calendar, never()).upsert(any());
    }

    private void stubSchedule(Object... entries) {
        when(store.items(DataKind.SCHEDULE)).thenReturn(Arrays.stream(entries).map(this::stored).toList());
    }

    // Shape of documents read from MongoDataStore: type plus model under "data"
    private Map<String, Object> stored(Object model) {
        try {
            Map<String, Object> document = new HashMap<>();
            document.put("type", model.getClass().getSimpleName());
            document.put("data", objectMapper.readValue(objectMapper.writeValueAsString(model), Map.class));
            return document;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static LessonEvent event(long id, EventCategory category, String description) {
        return new LessonEvent(id, DAY, 5, Optional.of("Historia"), category, "Sprawdzian", "4b SP000", Optional.of("73"), "Nowak Anna",
                description, LocalDateTime.of(2026, 10, 2, 10, 3, 27));
    }

    private static class InMemoryExportState implements ExportStateStore {

        private final Map<String, String> hashes = new HashMap<>();

        @Override
        public Map<String, String> exportedHashes() {
            return Map.copyOf(hashes);
        }

        @Override
        public void exported(String eventId, String hash, Instant at) {
            hashes.put(eventId, hash);
        }

        @Override
        public void removed(String eventId) {
            hashes.remove(eventId);
        }
    }
}
