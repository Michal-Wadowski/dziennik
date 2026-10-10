package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;

/**
 * School-wide entry, e.g. start of the school year or a day off.
 */
public record SchoolNotice(long id, LocalDate date, String text) implements ScheduleEntry {
}
