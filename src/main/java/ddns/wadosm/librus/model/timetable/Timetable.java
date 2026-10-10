package ddns.wadosm.librus.model.timetable;

import java.time.LocalDate;
import java.util.List;

/**
 * Lesson plan ("Plan lekcji") of one week, lessons ordered by day and lesson number.
 */
public record Timetable(TimetableWeek week, List<TimetableLesson> lessons) {

    public List<TimetableLesson> lessonsOn(LocalDate day) {
        return lessons.stream()
                .filter(lesson -> lesson.date().equals(day))
                .toList();
    }
}
