package ddns.wadosm.sync;

import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Subjects the teachers teach according to the stored timetable. Teachers sometimes enter an event, e.g. a science
 * test, without a subject, which then is the one its teacher teaches most.
 */
@Singleton
@RequiredArgsConstructor
class TeacherSubjects {

    private final DataStore store;

    UnaryOperator<ScheduleEntry> subjectGuesser() {
        Map<String, String> mainSubjects = mainSubjects();
        return entry -> entry instanceof LessonEvent event && event.subject().isEmpty()
                ? event.withSubject(Optional.ofNullable(mainSubjects.get(event.teacher())))
                : entry;
    }

    private Map<String, String> mainSubjects() {
        return store.items(DataKind.TIMETABLE).stream()
                .flatMap(item -> item.data(TimetableLesson.class).stream())
                .collect(Collectors.groupingBy(TimetableLesson::teacher,
                        Collectors.collectingAndThen(Collectors.groupingBy(TimetableLesson::subject, Collectors.counting()),
                                TeacherSubjects::mostFrequent)));
    }

    // On a tie the alphabetically first subject, so the guess does not change between syncs
    private static String mostFrequent(Map<String, Long> lessonsBySubject) {
        return lessonsBySubject.entrySet().stream()
                .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder())))
                .orElseThrow()
                .getKey();
    }
}
