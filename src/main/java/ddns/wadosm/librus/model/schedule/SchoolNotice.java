package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

/**
 * School-wide entry, e.g. start of the school year or a day off.
 */
@Serdeable
public record SchoolNotice(long id, LocalDate date, String text) implements ScheduleEntry {
}
