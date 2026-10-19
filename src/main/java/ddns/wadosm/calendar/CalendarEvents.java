package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TimeRange;

import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds calendar events from schedule events. An event with its own hours keeps them, an event bound to a lesson gets
 * that lesson's hours; without a lesson (number 0) or known hours it is an all-day event.
 */
final class CalendarEvents {

    static final String ID_PREFIX = "librus";
    private static final String DETAILS_URL = "https://synergia.librus.pl/terminarz/szczegoly/";
    private static final DateTimeFormatter LOCAL_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final int NOT_A_LESSON = 0;
    private static final int NEXT_DAY = 1;

    private CalendarEvents() {
    }

    /**
     * Google event ids allow only base32hex characters (0-9, a-v), which "librus" and digits are.
     */
    static String eventId(LessonEvent event) {
        return ID_PREFIX + event.id();
    }

    static CalendarEvent from(LessonEvent event, Map<Integer, TimeRange> lessonHours, String timeZone) {
        Optional<TimeRange> hours = event.hours().or(() -> Optional.of(event.lessonNumber())
                .filter(number -> number != NOT_A_LESSON)
                .map(lessonHours::get));
        return new CalendarEvent(
                eventId(event),
                summary(event),
                description(event),
                event.room().map(room -> "Sala " + room).orElse(null),
                hours.map(range -> CalendarEvent.EventTime.at(event.date().atTime(range.from()).format(LOCAL_DATE_TIME), timeZone))
                        .orElseGet(() -> CalendarEvent.EventTime.allDay(event.date().toString())),
                hours.map(range -> CalendarEvent.EventTime.at(event.date().atTime(range.to()).format(LOCAL_DATE_TIME), timeZone))
                        .orElseGet(() -> CalendarEvent.EventTime.allDay(event.date().plusDays(NEXT_DAY).toString())),
                CalendarEvent.CONFIRMED,
                null);
    }

    // "Sprawdzian: Język angielski", "Język polski: <first line of the description>", "Zajęcia z wychowawcą: Wycieczka"
    private static String summary(LessonEvent event) {
        String category = event.category() == EventCategory.UNKNOWN ? event.categoryLabel() : capitalized(event.categoryLabel());
        return switch (event.category()) {
            case OTHER_INFORMATION -> joined(event.subject(), firstLine(event.description()));
            case TRIP -> joined(event.subject(), category);
            default -> event.subject().map(subject -> category + ": " + subject).orElse(category);
        };
    }

    private static String joined(Optional<String> subject, String text) {
        return subject.map(name -> name + ": " + text).orElse(text);
    }

    private static String firstLine(String text) {
        return text.lines().findFirst().orElse("");
    }

    private static String description(LessonEvent event) {
        return Stream.of(
                        Optional.of(event.description()),
                        Optional.of(""),
                        Optional.of("Nauczyciel: " + event.teacher()),
                        Optional.of(event.lessonNumber()).filter(number -> number != NOT_A_LESSON).map(number -> "Lekcja nr: " + number),
                        event.room().map(room -> "Sala: " + room),
                        Optional.of("Dodano: " + event.addedAt().format(LOCAL_DATE_TIME).replace('T', ' ')),
                        Optional.of(DETAILS_URL + event.id()))
                .flatMap(Optional::stream)
                .collect(Collectors.joining("\n"));
    }

    private static String capitalized(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
