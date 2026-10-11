package ddns.wadosm.calendar;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Google Calendar event resource, only the fields set by the export.
 *
 * @param id base32hex id chosen by the export, so the same Librus event always maps to the same calendar event
 */
@Serdeable
public record CalendarEvent(String id, String summary, String description, @Nullable String location, EventTime start,
                            EventTime end, String status) {

    public static final String CONFIRMED = "confirmed";

    /**
     * Either a date (all-day event) or a local date-time with time zone.
     */
    @Serdeable
    public record EventTime(@Nullable String date, @Nullable String dateTime, @Nullable String timeZone) {

        public static EventTime allDay(String date) {
            return new EventTime(date, null, null);
        }

        public static EventTime at(String dateTime, String timeZone) {
            return new EventTime(null, dateTime, timeZone);
        }
    }
}
