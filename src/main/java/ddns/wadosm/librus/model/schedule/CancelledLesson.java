package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;

public record CancelledLesson(LocalDate date, String teacher, int lessonNumber, String subject) implements ScheduleEntry {
}
