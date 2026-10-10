package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public record ParentMeeting(
        LocalDate date,
        String topic,
        LocalTime time,
        String className,
        Optional<String> room,
        String teacher,
        String description,
        LocalDateTime addedAt) implements ScheduleEntry {
}
