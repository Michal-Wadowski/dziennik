package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;

/**
 * Entry of a kind the parser does not know yet; kept so nothing is silently lost.
 */
public record UnrecognizedEntry(LocalDate date, String text) implements ScheduleEntry {
}
