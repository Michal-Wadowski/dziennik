package ddns.wadosm.service;

import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.StoredChange;
import ddns.wadosm.store.StoredItem;
import ddns.wadosm.timeline.TimelineEvent;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Read access to collected data for the API; the place where filtering will live.
 */
@Singleton
@RequiredArgsConstructor
public class DataService {

    private final DataStore store;
    private final Clock clock;

    public Map<DataKind, List<StoredItem>> allKinds() {
        return allKinds(Set.of());
    }

    /**
     * Every kind; a kind is limited to the given scopes that have its format, other kinds are complete.
     * E.g. "2026-09" limits the schedule to September and leaves the timetable and grades untouched.
     */
    public Map<DataKind, List<StoredItem>> allKinds(Set<String> scopes) {
        Map<DataKind, List<StoredItem>> all = new EnumMap<>(DataKind.class);
        Stream.of(DataKind.values()).forEach(kind -> all.put(kind, items(kind, scopes)));
        return all;
    }

    /**
     * Items connected to one of the teachers (as teacher, author or sender), names matched regardless of word order.
     * Items without a teacher, such as school notices or subject summaries, are left out.
     */
    public Map<DataKind, List<StoredItem>> allKindsOfTeachers(Set<String> teachers, Set<String> scopes) {
        TeacherNames wanted = new TeacherNames(teachers);
        Map<DataKind, List<StoredItem>> filtered = new EnumMap<>(DataKind.class);
        allKinds(scopes).forEach((kind, items) -> filtered.put(kind, items.stream()
                .filter(item -> ItemTeachers.teacherOf(item).filter(wanted::contains).isPresent())
                .toList()));
        return filtered;
    }

    /**
     * All kinds filtered by the teachers of the timetable, i.e. those who teach the student.
     */
    public Map<DataKind, List<StoredItem>> allKindsOfTeachingStaff() {
        return allKindsOfTeachingStaff(Set.of(), Set.of());
    }

    /**
     * Like {@link #allKindsOfTeachingStaff()}, but the unfiltered kinds are returned in full (still limited by scopes).
     */
    public Map<DataKind, List<StoredItem>> allKindsOfTeachingStaff(Set<DataKind> unfiltered, Set<String> scopes) {
        Map<DataKind, List<StoredItem>> result = allKindsOfTeachers(teachers(), scopes);
        unfiltered.forEach(kind -> result.put(kind, items(kind, scopes)));
        return result;
    }

    /**
     * Events of the given months (all when none), newest first; events without time go after timed ones of their day.
     */
    public List<StoredItem> timeline(Set<String> scopes) {
        return items(DataKind.EVENTS, scopes).stream()
                .sorted(Comparator.comparing((StoredItem item) -> event(item).date())
                        .thenComparing(item -> event(item).time().orElse(LocalTime.MIN))
                        .reversed())
                .toList();
    }

    private static TimelineEvent event(StoredItem item) {
        return item.data(TimelineEvent.class).orElseThrow();
    }

    public boolean hasMessage(long id) {
        return store.items(DataKind.INBOX).stream()
                .flatMap(item -> item.data(MessageSummary.class).stream())
                .anyMatch(message -> message.id() == id);
    }

    public List<StoredItem> items(DataKind kind) {
        return store.items(kind);
    }

    /**
     * Items of the kind, limited to the given scopes that have its format; complete when none has.
     */
    public List<StoredItem> items(DataKind kind, Set<String> scopes) {
        Set<String> ownScopes = scopes.stream().filter(kind::hasScope).collect(Collectors.toSet());
        return ownScopes.isEmpty() ? store.items(kind) : store.items(kind, ownScopes);
    }

    /**
     * Whether the scope has the format of some kind; unknown formats would otherwise select nothing silently.
     */
    public static boolean isKnownScope(String scope) {
        return Stream.of(DataKind.values()).anyMatch(kind -> kind.hasScope(scope));
    }

    /**
     * Changes within the given period up to now, newest first.
     */
    public List<StoredChange> changes(Duration period) {
        return store.changes(Instant.now(clock).minus(period));
    }

    public Set<String> subjects() {
        return timetableLessons()
                .map(TimetableLesson::subject)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    public Set<String> teachers() {
        return timetableLessons()
                .map(TimetableLesson::teacher)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private Stream<TimetableLesson> timetableLessons() {
        return store.items(DataKind.TIMETABLE).stream()
                .flatMap(item -> item.data(TimetableLesson.class).stream());
    }
}
