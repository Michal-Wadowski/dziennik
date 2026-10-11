package ddns.wadosm.sync;

import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectSummary;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.SyncItem;
import ddns.wadosm.timeline.EventType;
import ddns.wadosm.timeline.TimelineEvent;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TimelineEventsTest {

    private static final LocalDate SEPTEMBER_DAY = LocalDate.of(2026, 9, 21);
    private static final LocalDate OCTOBER_DAY = LocalDate.of(2026, 10, 6);
    private static final String WHOLE_SET = DataKind.WHOLE_SET;
    private static final String TEACHER = "Kamiński Piotr";

    private final InMemoryDataStore store = new InMemoryDataStore();
    private final Synchronizer synchronizer = new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()),
            Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC));
    private final TimelineEvents timelineEvents = new TimelineEvents(store);

    @BeforeEach
    void collect() {
        synchronizer.sync(DataKind.TIMETABLE, Set.of("2026-10-05_2026-10-11"), List.of(new SyncItem("lesson:1", "2026-10-05_2026-10-11",
                new TimetableLesson(OCTOBER_DAY, 5, LocalTime.of(11, 45), LocalTime.of(12, 30), "Historia", TEACHER, Optional.empty()))));
        syncGrades(grade("5"));
        syncAttendance(late(SEPTEMBER_DAY, 5), late(OCTOBER_DAY, 5));
    }

    @Test
    void derives_grade_event_at_grade_date() {
        assertThat(event("event:grade:3224658")).isEqualTo(new TimelineEvent(EventType.GRADE, "grade:3224658", OCTOBER_DAY,
                Optional.empty(), "Matematyka", TEACHER, "5 (Kartkówka)"));
    }

    @Test
    void derives_attendance_event_at_lesson_start() {
        assertThat(event("event:attendance:2026-10-06:5")).isEqualTo(new TimelineEvent(EventType.ATTENDANCE, "attendance:2026-10-06:5",
                OCTOBER_DAY, Optional.of(LocalTime.of(11, 45)), "Historia", TEACHER, "spóźnienie"));
    }

    @Test
    void scopes_events_by_month_they_happened() {
        assertThat(timelineEvents.derive().items()).extracting(SyncItem::key, SyncItem::scope).containsExactlyInAnyOrder(
                tuple("event:grade:3224658", "2026-10"),
                tuple("event:attendance:2026-09-21:5", "2026-09"),
                tuple("event:attendance:2026-10-06:5", "2026-10"));
    }

    @Test
    void ignores_subject_summaries() {
        synchronizer.sync(DataKind.GRADES, Set.of(WHOLE_SET), List.of(
                new SyncItem("grade:3224658", WHOLE_SET, new SubjectGrade("Matematyka", grade("5"))),
                new SyncItem("subject:Matematyka", WHOLE_SET, new SubjectSummary("Matematyka", Optional.of("5"), Optional.empty(),
                        Optional.empty()))));

        assertThat(timelineEvents.derive().items()).extracting(SyncItem::key).doesNotContain("event:subject:Matematyka");
    }

    @Test
    void updates_event_when_its_source_changes() {
        syncEvents();
        syncGrades(grade("6"));

        SyncResult result = syncEvents();

        assertThat(result).isEqualTo(new SyncResult(DataKind.EVENTS, 0, 1, 0, 2));
        assertThat(storedEvent("event:grade:3224658").title()).isEqualTo("6 (Kartkówka)");
    }

    @Test
    void removes_event_with_its_source_also_from_month_without_events_left() {
        syncEvents();
        syncAttendance(late(OCTOBER_DAY, 5));

        SyncResult result = syncEvents();

        assertThat(result.removed()).isEqualTo(1);
        assertThat(store.keys(DataKind.EVENTS)).doesNotContain("event:attendance:2026-09-21:5");
    }

    @Test
    void writes_nothing_when_sources_did_not_change() {
        syncEvents();

        assertThat(syncEvents()).isEqualTo(new SyncResult(DataKind.EVENTS, 0, 0, 0, 3));
    }

    private SyncResult syncEvents() {
        TimelineEvents.Derived derived = timelineEvents.derive();
        return synchronizer.sync(DataKind.EVENTS, derived.scopes(), derived.items());
    }

    private void syncGrades(Grade grade) {
        synchronizer.sync(DataKind.GRADES, Set.of(WHOLE_SET),
                List.of(new SyncItem("grade:" + grade.id(), WHOLE_SET, new SubjectGrade("Matematyka", grade))));
    }

    private void syncAttendance(AttendanceEntry... entries) {
        synchronizer.sync(DataKind.ATTENDANCE, Set.of(WHOLE_SET), Arrays.stream(entries)
                .map(entry -> new SyncItem("attendance:" + entry.date() + ":" + entry.lessonNumber(), WHOLE_SET, entry))
                .toList());
    }

    private TimelineEvent event(String key) {
        return timelineEvents.derive().items().stream()
                .filter(item -> item.key().equals(key))
                .map(item -> (TimelineEvent) item.data())
                .findFirst()
                .orElseThrow();
    }

    private TimelineEvent storedEvent(String key) {
        return store.items(DataKind.EVENTS).stream()
                .filter(item -> item.key().equals(key))
                .flatMap(item -> item.data(TimelineEvent.class).stream())
                .findFirst()
                .orElseThrow();
    }

    private static Grade grade(String value) {
        return new Grade(3224658, 1, value, Optional.empty(), "Kartkówka", OCTOBER_DAY, TEACHER, TEACHER, Optional.empty(),
                Optional.empty(), false);
    }

    private static AttendanceEntry late(LocalDate date, int lessonNumber) {
        return new AttendanceEntry(date, 1, lessonNumber, AttendanceType.LATE, "sp", "spóźnienie", "Historia", TEACHER, TEACHER, false);
    }
}
