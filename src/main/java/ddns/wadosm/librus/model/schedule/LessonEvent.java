package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;
import lombok.With;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Test, quiz or other information announced by a teacher for a lesson.
 *
 * @param id           Librus id of the event details page
 * @param lessonNumber 0 when the event is not bound to a lesson
 * @param hours        own time of an event not bound to a lesson, e.g. a school trip
 * @param subject      missing for events not bound to a subject
 */
@Serdeable
public record LessonEvent(
        long id,
        LocalDate date,
        int lessonNumber,
        Optional<TimeRange> hours,
        @With Optional<String> subject,
        EventCategory category,
        String categoryLabel,
        String className,
        Optional<String> room,
        String teacher,
        String description,
        LocalDateTime addedAt) implements ScheduleEntry {
}
