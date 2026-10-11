package ddns.wadosm.store;

import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.librus.model.timetable.TimetableLesson;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Hours of lesson numbers. They are fixed for the school, so any stored timetable week tells them.
 */
public final class LessonHours {

    private LessonHours() {
    }

    public static Map<Integer, TimeRange> from(DataStore store) {
        return store.items(DataKind.TIMETABLE).stream()
                .flatMap(item -> item.data(TimetableLesson.class).stream())
                .collect(Collectors.toMap(TimetableLesson::lessonNumber, lesson -> new TimeRange(lesson.from(), lesson.to()),
                        (first, other) -> first));
    }
}
