package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.EventCategory;
import io.micronaut.context.annotation.ConfigurationProperties;

import java.util.List;

/**
 * @param calendarId      Google calendar shared with the service account ("Make changes to events")
 * @param credentialsFile service account JSON key
 * @param categories      schedule event categories exported, e.g. tests, quizzes, other information and trips
 */
@ConfigurationProperties("dziennik.calendar")
public record CalendarProperties(boolean enabled, String calendarId, String credentialsFile, List<EventCategory> categories,
                                 String timeZone) {
}
