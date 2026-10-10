package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;

/**
 * @param teacher the teacher named in "Zastępstwo z ..." (substitution with)
 */
public record Substitution(LocalDate date, String teacher, int lessonNumber, String subject) implements ScheduleEntry {
}
