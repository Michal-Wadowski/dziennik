package ddns.wadosm.service;

import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.StoredChange;
import ddns.wadosm.store.StoredItem;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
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
        return Stream.of(DataKind.values())
                .collect(Collectors.toMap(Function.identity(), store::items, (first, second) -> first,
                        () -> new EnumMap<>(DataKind.class)));
    }

    /**
     * Items connected to one of the teachers (as teacher, author or sender), names matched regardless of word order.
     * Items without a teacher, such as school notices or subject summaries, are left out.
     */
    public Map<DataKind, List<StoredItem>> allKinds(Set<String> teachers) {
        TeacherNames wanted = new TeacherNames(teachers);
        Map<DataKind, List<StoredItem>> filtered = new EnumMap<>(DataKind.class);
        allKinds().forEach((kind, items) -> filtered.put(kind, items.stream()
                .filter(item -> ItemTeachers.teacherOf(item).filter(wanted::contains).isPresent())
                .toList()));
        return filtered;
    }

    public List<StoredItem> items(DataKind kind) {
        return store.items(kind);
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
