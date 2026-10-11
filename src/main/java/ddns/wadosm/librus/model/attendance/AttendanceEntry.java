package ddns.wadosm.librus.model.attendance;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

/**
 * @param mark      as shown on the page, e.g. "sp"
 * @param typeLabel type as described by Librus, e.g. "spóźnienie"
 */
@Serdeable
public record AttendanceEntry(
        LocalDate date,
        int period,
        int lessonNumber,
        AttendanceType type,
        String mark,
        String typeLabel,
        String subject,
        String teacher,
        String addedBy,
        boolean schoolTrip) {
}
