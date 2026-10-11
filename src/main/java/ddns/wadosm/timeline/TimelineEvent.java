package ddns.wadosm.timeline;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Something that happened at a known time, derived from collected data (e.g. a grade or an absence).
 *
 * @param sourceKey key of the item the event is derived from; the event follows changes of that item
 * @param time      known for events bound to a lesson
 * @param title     short description, e.g. "5 (Kartkówka)" or "spóźnienie"
 */
@Serdeable
public record TimelineEvent(EventType type, String sourceKey, LocalDate date, Optional<LocalTime> time, String subject, String teacher,
                            String title) {
}
