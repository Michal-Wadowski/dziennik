package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;
import java.util.Optional;

/**
 * @param hours missing when the teacher is absent the whole day
 */
public record TeacherAbsence(long id, LocalDate date, String teacher, Optional<TimeRange> hours) implements ScheduleEntry {
}
