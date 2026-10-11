package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

/**
 * @param teacher the teacher named in "Zastępstwo z ..." (substitution with)
 */
@Serdeable
public record Substitution(LocalDate date, String teacher, int lessonNumber, String subject) implements ScheduleEntry {
}
