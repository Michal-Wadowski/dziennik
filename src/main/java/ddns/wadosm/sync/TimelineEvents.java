package ddns.wadosm.sync;

import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.LessonHours;
import ddns.wadosm.store.StoredItem;
import ddns.wadosm.store.SyncItem;
import ddns.wadosm.timeline.EventType;
import ddns.wadosm.timeline.TimelineEvent;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Derives timeline events from the stored grades and attendance. Events are recomputed from the current state on every
 * sync, so an event follows its source: it changes when the source changes and disappears with it.
 */
@Singleton
@RequiredArgsConstructor
public class TimelineEvents {

    private static final String KEY_PREFIX = "event:";

    private final DataStore store;

    /**
     * Events with the scopes to sync them in: the months of the events plus every stored month, so events of removed
     * sources are removed also in months that have no events any more.
     */
    public Derived derive() {
        Map<Integer, TimeRange> lessonHours = LessonHours.from(store);
        List<SyncItem> events = Stream.concat(
                        store.items(DataKind.GRADES).stream().flatMap(TimelineEvents::gradeEvent),
                        store.items(DataKind.ATTENDANCE).stream().flatMap(item -> attendanceEvent(item, lessonHours)))
                .toList();
        Set<String> scopes = Stream.concat(
                        events.stream().map(SyncItem::scope),
                        store.items(DataKind.EVENTS).stream().map(StoredItem::scope))
                .collect(Collectors.toSet());
        return new Derived(scopes, events);
    }

    private static Stream<SyncItem> gradeEvent(StoredItem item) {
        return item.data(SubjectGrade.class).stream().map(subjectGrade -> {
            Grade grade = subjectGrade.grade();
            return event(item, new TimelineEvent(EventType.GRADE, item.key(), grade.date(), Optional.empty(), subjectGrade.subject(),
                    grade.teacher(), grade.value() + " (" + grade.category() + ")"));
        });
    }

    private static Stream<SyncItem> attendanceEvent(StoredItem item, Map<Integer, TimeRange> lessonHours) {
        return item.data(AttendanceEntry.class).stream().map(entry -> event(item, new TimelineEvent(EventType.ATTENDANCE, item.key(),
                entry.date(), Optional.ofNullable(lessonHours.get(entry.lessonNumber())).map(TimeRange::from), entry.subject(),
                entry.teacher(), entry.typeLabel())));
    }

    private static SyncItem event(StoredItem source, TimelineEvent event) {
        return new SyncItem(KEY_PREFIX + source.key(), month(event.date()), event);
    }

    private static String month(LocalDate date) {
        return YearMonth.from(date).toString();
    }

    public record Derived(Set<String> scopes, List<SyncItem> items) {
    }
}
