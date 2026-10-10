package ddns.wadosm.librus.model.timetable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * @param room e.g. "53", or "Ł" for the sports hall
 */
public record TimetableLesson(
        LocalDate date,
        int lessonNumber,
        LocalTime from,
        LocalTime to,
        String subject,
        String teacher,
        Optional<String> room) {
}
