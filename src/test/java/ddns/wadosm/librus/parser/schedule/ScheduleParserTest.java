package ddns.wadosm.librus.parser.schedule;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.parser.LibrusContentException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
class ScheduleParserTest {

    private static final String CLASS_NAME = "4b SP000";
    private static final String POLISH = "Język polski";

    private final ScheduleParser parser = new ScheduleParser();

    @Nested
    class October {

        private final Schedule schedule = parser.parse(RawResponses.read("terminarz/2026-10.html"));

        @Test
        void logs_all_entries() {
            logEntries(schedule);

            assertThat(schedule.entries()).isNotEmpty();
        }

        @Test
        void reads_selected_month() {
            assertThat(schedule.month()).isEqualTo(YearMonth.of(2026, 10));
        }

        @Test
        void recognizes_all_entries() {
            assertThat(schedule.entriesOf(UnrecognizedEntry.class)).isEmpty();
        }

        @Test
        void parses_teacher_absence_with_hours() {
            assertThat(on(schedule, 1)).containsExactly(new TeacherAbsence(3098711, date(2026, 10, 1), "Kowalczyk Maria",
                    Optional.of(new TimeRange(LocalTime.of(8, 55), LocalTime.of(13, 35)))));
        }

        @Test
        void parses_lesson_event_with_room() {
            assertThat(on(schedule, 2)).containsExactly(new LessonEvent(10684183, date(2026, 10, 2), 6, Optional.empty(), Optional.of(POLISH),
                    EventCategory.OTHER_INFORMATION, "inne informacje", CLASS_NAME, Optional.of("70"), "Szymańska Ewelina",
                    "Ortografia ó/u - możliwość poprawy sprawdzianu oraz napisanie przez osoby nieobecne 22 IX",
                    LocalDateTime.of(2026, 9, 25, 11, 38, 2)));
        }

        @Test
        void parses_lesson_event_outside_lessons_without_room() {
            assertThat(on(schedule, 5)).containsExactly(new LessonEvent(10715597, date(2026, 10, 5), 0, Optional.empty(), Optional.of(POLISH),
                    EventCategory.OTHER_INFORMATION, "inne informacje", CLASS_NAME, Optional.empty(), "Szymańska Ewelina",
                    "Nauczyć się pięknie czytać s. 14- 16 Koszmarny Karolek i prześwietne święta",
                    LocalDateTime.of(2026, 10, 2, 12, 56, 19)));
        }

        @Test
        void parses_lesson_event_with_time_instead_of_lesson() {
            assertThat(on(schedule, 6)).containsExactly(new LessonEvent(10700001, date(2026, 10, 6), 0,
                    Optional.of(new TimeRange(LocalTime.of(9, 0), LocalTime.of(12, 30))), Optional.of("Zajęcia z wychowawcą"),
                    EventCategory.TRIP, "Wycieczka", CLASS_NAME, Optional.empty(), "Nowak-Wiśniewska Ewa", "Wycieczka do muzeum",
                    LocalDateTime.of(2026, 10, 1, 9, 15, 0)));
        }

        @Test
        void keeps_multiline_description() {
            assertThat(on(schedule, 9)).singleElement()
                    .isInstanceOfSatisfying(LessonEvent.class, event -> {
                        assertThat(event.category()).isEqualTo(EventCategory.TEST);
                        assertThat(event.subject()).contains("Język angielski");
                        assertThat(event.room()).contains("71");
                        assertThat(event.teacher()).isEqualTo("Zielińska Anna");
                        assertThat(event.description()).isEqualTo("""
                                Sprawdzian po rozdziale pierwszym Unit 1.
                                Szczegółowe informacje do powtórzenia znajdują się na str.18-19 w Podręczniku.""");
                        assertThat(event.addedAt()).isEqualTo(LocalDateTime.of(2026, 10, 2, 10, 3, 27));
                    });
        }

        @Test
        void parses_history_test() {
            assertThat(on(schedule, 21)).containsExactly(new LessonEvent(10731798, date(2026, 10, 21), 1, Optional.empty(), Optional.of("Historia"),
                    EventCategory.TEST, "Sprawdzian", CLASS_NAME, Optional.of("73"), "Dąbrowski Jan",
                    "Dział I Dawniej i dziś.", LocalDateTime.of(2026, 10, 7, 8, 24, 25)));
        }

        @Test
        void parses_event_without_subject() {
            assertThat(on(schedule, 26)).singleElement()
                    .isInstanceOfSatisfying(LessonEvent.class, event -> {
                        assertThat(event.subject()).isEmpty();
                        assertThat(event.category()).isEqualTo(EventCategory.TEST);
                        assertThat(event.lessonNumber()).isZero();
                        assertThat(event.teacher()).isEqualTo("Lewandowska Zofia");
                        assertThat(event.description()).isEqualTo("Przyroda, dział 1");
                    });
        }
    }

    @Nested
    class September {

        private final Schedule schedule = parser.parse(RawResponses.read("terminarz/2026-09.html"));

        @Test
        void logs_all_entries() {
            logEntries(schedule);

            assertThat(schedule.entries()).isNotEmpty();
        }

        @Test
        void reads_selected_month() {
            assertThat(schedule.month()).isEqualTo(YearMonth.of(2026, 9));
        }

        @Test
        void recognizes_all_entries() {
            assertThat(schedule.entriesOf(UnrecognizedEntry.class)).isEmpty();
        }

        @Test
        void parses_school_notice() {
            assertThat(on(schedule, 1)).containsExactly(
                    new SchoolNotice(3066263, date(2026, 9, 1), "Rozpoczęcie roku szkolnego 2026/2027: SP000"));
        }

        @Test
        void parses_several_events_of_one_day() {
            assertThat(on(schedule, 7))
                    .extracting(entry -> ((LessonEvent) entry).subject().orElseThrow(), entry -> ((LessonEvent) entry).category())
                    .containsExactly(
                            tuple(POLISH, EventCategory.OTHER_INFORMATION),
                            tuple("Matematyka", EventCategory.TEST));
        }

        @Test
        void parses_parent_meeting() {
            assertThat(on(schedule, 8)).containsExactly(new ParentMeeting(date(2026, 9, 8), "Zebranie organizacyjne",
                    LocalTime.of(17, 30), CLASS_NAME, Optional.of("62"), "Nowak-Wiśniewska Ewa", "Zebranie organizacyjne.",
                    LocalDateTime.of(2026, 9, 2, 10, 24, 54)));
        }

        @Test
        void parses_whole_day_absence_and_cancelled_lesson() {
            assertThat(on(schedule, 10)).containsExactly(
                    new TeacherAbsence(3075317, date(2026, 9, 10), "Kamiński Piotr", Optional.empty()),
                    new CancelledLesson(date(2026, 9, 10), "Piotr Kamiński", 6, "Muzyka"));
        }

        @Test
        void parses_quiz() {
            assertThat(on(schedule, 17)).containsExactly(new LessonEvent(10639335, date(2026, 9, 17), 5, Optional.empty(), Optional.of("Matematyka"),
                    EventCategory.QUIZ, "kartkówka", CLASS_NAME, Optional.empty(), "Nowak-Wiśniewska Ewa",
                    "Rachunki pamięciowe - mnożenie i dzielenie ( w zakresie 100)", LocalDateTime.of(2026, 9, 15, 8, 39, 24)));
        }

        @Test
        void parses_absences_substitution_and_event_of_one_day() {
            List<ScheduleEntry> entries = on(schedule, 30);

            assertThat(entries).hasSize(5);
            assertThat(entries).filteredOn(TeacherAbsence.class::isInstance).hasSize(3);
            assertThat(entries).contains(new Substitution(date(2026, 9, 30), "Ola Kozłowska", 3, POLISH));
            assertThat(entries.getLast()).isInstanceOfSatisfying(LessonEvent.class, event -> {
                assertThat(event.subject()).contains("Historia");
                assertThat(event.category()).isEqualTo(EventCategory.QUIZ);
                assertThat(event.description()).isEqualTo("Obliczanie dat - który to wiek i jego połowa.");
                assertThat(event.addedAt()).isEqualTo(LocalDateTime.of(2026, 9, 23, 8, 45, 58));
            });
        }
    }

    @Test
    void fails_on_page_without_calendar() {
        assertThatThrownBy(() -> parser.parse("<html><body>Brak dostępu</body></html>"))
                .isInstanceOf(LibrusContentException.class);
    }

    private static void logEntries(Schedule schedule) {
        log.info("Schedule {} - {} entries:\n{}", schedule.month(), schedule.entries().size(), schedule.entries().stream()
                .map(ScheduleEntry::toString)
                .collect(Collectors.joining("\n")));
    }

    private static List<ScheduleEntry> on(Schedule schedule, int dayOfMonth) {
        LocalDate date = schedule.month().atDay(dayOfMonth);
        return schedule.entries().stream()
                .filter(entry -> entry.date().equals(date))
                .toList();
    }

    private static LocalDate date(int year, int month, int day) {
        return LocalDate.of(year, month, day);
    }
}
