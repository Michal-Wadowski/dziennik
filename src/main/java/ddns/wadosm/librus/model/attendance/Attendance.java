package ddns.wadosm.librus.model.attendance;

import java.util.List;

/**
 * Absences, lateness and releases ("Nieobecności"), in page order (newest first).
 */
public record Attendance(List<AttendanceEntry> entries) {
}
