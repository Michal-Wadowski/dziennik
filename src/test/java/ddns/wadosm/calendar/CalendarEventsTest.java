package ddns.wadosm.calendar;

import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TimeRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarEventsTest {

    private static final String WARSAW = "Europe/Warsaw";
    private static final Map<Integer, TimeRange> HOURS = Map.of(5, new TimeRange(LocalTime.of(11, 45), LocalTime.of(12, 30)));

    @Test
    void times_event_by_its_lesson_hours() {
        CalendarEvent event = CalendarEvents.from(test(5, Optional.of("Język angielski"), Optional.of("71")), HOURS, WARSAW);

        assertThat(event.id()).isEqualTo("librus10713784");
        assertThat(event.summary()).isEqualTo("Sprawdzian: Język angielski");
        assertThat(event.location()).isEqualTo("Sala 71");
        assertThat(event.start()).isEqualTo(CalendarEvent.EventTime.at("2026-10-09T11:45:00", WARSAW));
        assertThat(event.end()).isEqualTo(CalendarEvent.EventTime.at("2026-10-09T12:30:00", WARSAW));
        assertThat(event.status()).isEqualTo(CalendarEvent.CONFIRMED);
    }

    @Test
    void makes_all_day_event_when_not_bound_to_lesson() {
        CalendarEvent event = CalendarEvents.from(test(0, Optional.empty(), Optional.empty()), HOURS, WARSAW);

        assertThat(event.summary()).isEqualTo("Sprawdzian");
        assertThat(event.location()).isNull();
        assertThat(event.start()).isEqualTo(CalendarEvent.EventTime.allDay("2026-10-09"));
        assertThat(event.end()).isEqualTo(CalendarEvent.EventTime.allDay("2026-10-10"));
    }

    @Test
    void makes_all_day_event_when_lesson_hours_unknown() {
        assertThat(CalendarEvents.from(test(9, Optional.of("Historia"), Optional.empty()), HOURS, WARSAW).start())
                .isEqualTo(CalendarEvent.EventTime.allDay("2026-10-09"));
    }

    @Test
    void describes_event_with_teacher_room_and_link() {
        String description = CalendarEvents.from(test(5, Optional.of("Język angielski"), Optional.of("71")), HOURS, WARSAW).description();

        assertThat(description).isEqualTo("""
                Unit 1
                Rozdział pierwszy

                Nauczyciel: Zielińska Anna
                Lekcja nr: 5
                Sala: 71
                Dodano: 2026-10-02 10:03:27
                https://synergia.librus.pl/terminarz/szczegoly/10713784""");
    }

    @Test
    void capitalizes_quiz_category() {
        LessonEvent quiz = new LessonEvent(1, LocalDate.of(2026, 9, 17), 5, Optional.of("Matematyka"), EventCategory.QUIZ, "kartkówka",
                "4b SP000", Optional.empty(), "Nowak Anna", "Rachunki", LocalDateTime.of(2026, 9, 15, 8, 39, 24));

        assertThat(CalendarEvents.from(quiz, HOURS, WARSAW).summary()).isEqualTo("Kartkówka: Matematyka");
    }

    private static LessonEvent test(int lessonNumber, Optional<String> subject, Optional<String> room) {
        return new LessonEvent(10713784, LocalDate.of(2026, 10, 9), lessonNumber, subject, EventCategory.TEST, "Sprawdzian", "4b SP000",
                room, "Zielińska Anna", "Unit 1\nRozdział pierwszy", LocalDateTime.of(2026, 10, 2, 10, 3, 27));
    }
}
