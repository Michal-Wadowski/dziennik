package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

@Serdeable
public record CancelledLesson(LocalDate date, String teacher, int lessonNumber, String subject) implements ScheduleEntry {
}
