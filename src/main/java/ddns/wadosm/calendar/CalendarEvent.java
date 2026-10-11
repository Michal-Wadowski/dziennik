package ddns.wadosm.calendar;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.Map;
import java.util.Optional;

/**
 * Google Calendar event resource, only the fields set by the export.
 *
 * @param id                 base32hex id chosen by the export, so the same Librus event always maps to the same calendar event
 * @param extendedProperties marks events written by the export, with the hash of their content
 */
@Serdeable
public record CalendarEvent(String id, String summary, String description, @Nullable String location, EventTime start,
                            EventTime end, String status, @Nullable ExtendedProperties extendedProperties) {

    public static final String CONFIRMED = "confirmed";
    static final String SOURCE_PROPERTY = "source";
    static final String SOURCE = "dziennik";
    static final String HASH_PROPERTY = "hash";

    /**
     * The event as written by the export: marked as its own and carrying the hash of its content, so the next export
     * can find it, tell whether it changed and delete it when it is no longer wanted.
     */
    public CalendarEvent exported(String contentHash) {
        return new CalendarEvent(id, summary, description, location, start, end, status,
                new ExtendedProperties(Map.of(SOURCE_PROPERTY, SOURCE, HASH_PROPERTY, contentHash)));
    }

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

    /**
     * Private properties are visible only to the calendar's API clients, not in the calendar UI.
     */
    @Serdeable
    public record ExtendedProperties(@JsonProperty("private") @Nullable Map<String, String> privateProperties) {

        Optional<String> property(String name) {
            return Optional.ofNullable(privateProperties).map(properties -> properties.get(name));
        }
    }
}
