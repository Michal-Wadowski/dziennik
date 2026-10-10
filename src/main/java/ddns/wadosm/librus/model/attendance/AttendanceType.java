package ddns.wadosm.librus.model.attendance;

import java.util.stream.Stream;

/**
 * Marks as listed in the legend of the attendance page.
 */
public enum AttendanceType {

    ABSENCE("nb"),
    EXCUSED_ABSENCE("u"),
    LATE("sp"),
    RELEASED("zw"),
    UNKNOWN("");

    private final String mark;

    AttendanceType(String mark) {
        this.mark = mark;
    }

    public static AttendanceType fromMark(String mark) {
        return Stream.of(values())
                .filter(type -> type.mark.equalsIgnoreCase(mark.strip()))
                .findFirst()
                .orElse(UNKNOWN);
    }
}
