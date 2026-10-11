package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;
import java.util.Optional;

/**
 * @param hours missing when the teacher is absent the whole day
 */
@Serdeable
public record TeacherAbsence(long id, LocalDate date, String teacher, Optional<TimeRange> hours) implements ScheduleEntry {
}
