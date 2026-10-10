package ddns.wadosm.librus.model.schedule;

import java.time.YearMonth;
import java.util.List;

/**
 * Calendar of one month ("Terminarz"), entries in calendar order.
 */
public record Schedule(YearMonth month, List<ScheduleEntry> entries) {

    public <T extends ScheduleEntry> List<T> entriesOf(Class<T> type) {
        return entries.stream()
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }
}
