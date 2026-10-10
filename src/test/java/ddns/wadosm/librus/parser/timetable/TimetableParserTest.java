package ddns.wadosm.librus.parser.timetable;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.librus.parser.LibrusContentException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
class TimetableParserTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 10, 5);
    private static final int LESSONS_PER_WEEK = 27;

    private final TimetableParser parser = new TimetableParser();

    @Nested
    class FirstWeek {

        private final Timetable timetable = parser.parse(RawResponses.read("przegladaj_plan_lekcji/2026-10-05.html"));

        @Test
        void logs_all_entries() {
            logLessons(timetable);

            assertThat(timetable.lessons()).isNotEmpty();
        }

        @Test
        void reads_selected_week() {
            assertThat(timetable.week()).isEqualTo(new TimetableWeek(MONDAY, LocalDate.of(2026, 10, 11)));
        }

        @Test
        void parses_all_lessons() {
            assertThat(timetable.lessons()).hasSize(LESSONS_PER_WEEK);
        }

        @Test
        void parses_lesson() {
            assertThat(timetable.lessons().getFirst()).isEqualTo(new TimetableLesson(MONDAY, 1, LocalTime.of(8, 0), LocalTime.of(8, 45),
                    "Informatyka", "Zielińska Anna", Optional.of("53")));
        }

        @Test
        void parses_lessons_of_one_day_in_order() {
            assertThat(timetable.lessonsOn(MONDAY))
                    .extracting(TimetableLesson::lessonNumber, TimetableLesson::subject, TimetableLesson::room)
                    .containsExactly(
                            tuple(1, "Informatyka", Optional.of("53")),
                            tuple(2, "Język polski", Optional.of("70")),
                            tuple(3, "Wychowanie fizyczne", Optional.of("Ł")),
                            tuple(4, "Przyroda", Optional.of("66")),
                            tuple(5, "Przyroda", Optional.of("66")),
                            tuple(6, "Matematyka", Optional.of("72")));
        }

        @Test
        void keeps_hyphenated_teacher_name() {
            assertThat(timetable.lessonsOn(MONDAY).getLast().teacher()).isEqualTo("Nowak-Wiśniewska Ewa");
        }

        @Test
        void has_no_lessons_on_weekend() {
            assertThat(timetable.lessonsOn(LocalDate.of(2026, 10, 10))).isEmpty();
            assertThat(timetable.lessonsOn(LocalDate.of(2026, 10, 11))).isEmpty();
        }
    }

    @Nested
    class SecondWeek {

        private final Timetable timetable = parser.parse(RawResponses.read("przegladaj_plan_lekcji/2026-10-12.html"));

        @Test
        void logs_all_entries() {
            logLessons(timetable);

            assertThat(timetable.lessons()).isNotEmpty();
        }

        @Test
        void reads_selected_week() {
            assertThat(timetable.week()).isEqualTo(new TimetableWeek(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 18)));
        }

        @Test
        void has_lessons_only_within_week() {
            assertThat(timetable.lessons()).allSatisfy(lesson -> assertThat(timetable.week().contains(lesson.date())).isTrue());
        }
    }

    @Test
    void parses_lesson_without_room() {
        String html = """
                <select name="tydzien"><option value="2026-10-05_2026-10-11" selected="selected">05.10 - 11.10</option></select>
                <table class="decorated plan-lekcji"><tr class="line1"><td class="center">3</td><th>09:55 - 10:40</th>
                <td class="line1" id="timetableEntryBox" data-date="2026-10-05" data-time_from="09:55" data-time_to="10:40">
                <div class="text"><b>Religia</b><br/>-Mazur&nbsp;Halina</div></td></tr></table>""";

        assertThat(parser.parse(html).lessons()).containsExactly(new TimetableLesson(MONDAY, 3, LocalTime.of(9, 55),
                LocalTime.of(10, 40), "Religia", "Mazur Halina", Optional.empty()));
    }

    @Test
    void fails_on_page_without_week() {
        assertThatThrownBy(() -> parser.parse("<div class=\"container static\"><h2 class=\"inside\">Brak dostępu</h2></div>"))
                .isInstanceOf(LibrusContentException.class);
    }

    private static void logLessons(Timetable timetable) {
        log.info("Timetable {} - {} lessons:\n{}", timetable.week(), timetable.lessons().size(), timetable.lessons().stream()
                .map(TimetableLesson::toString)
                .collect(Collectors.joining("\n")));
    }
}
