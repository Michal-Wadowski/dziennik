package ddns.wadosm.librus.parser.grade;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.parser.LibrusContentException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
class GradesParserTest {

    private static final int FIRST_PERIOD = 1;
    private static final int ALL_GRADES = 35;

    private final GradesParser parser = new GradesParser();
    private final Grades grades = parser.parse(RawResponses.read("przegladaj_oceny/2026-10.html"));

    @Test
    void logs_all_entries() {
        log.info("{} subjects:\n{}", grades.subjects().size(), grades.subjects().stream()
                .map(subject -> subject.subject() + ":\n" + subject.grades().stream()
                        .map(grade -> "    " + grade)
                        .collect(Collectors.joining("\n")))
                .collect(Collectors.joining("\n")));

        assertThat(grades.subjects()).isNotEmpty();
    }

    @Test
    void parses_all_subjects_in_page_order() {
        assertThat(grades.subjects())
                .extracting(SubjectGrades::subject)
                .hasSize(14)
                .startsWith("Edukacja Zdrowotna", "Etyka", "Historia")
                .endsWith("Zajęcia praktyczno-techniczne", "Zajęcia z wychowawcą");
    }

    @Test
    void parses_all_grades() {
        assertThat(grades.subjects().stream().mapToInt(subject -> subject.grades().size()).sum()).isEqualTo(ALL_GRADES);
    }

    @Test
    void parses_grade_from_tooltip() {
        assertThat(subject("Edukacja Zdrowotna").grades()).containsExactly(new Grade(2131526, FIRST_PERIOD, "6", Optional.empty(),
                "zadanie", LocalDate.of(2026, 9, 30), "Zielińska Anna", "Zielińska Anna", Optional.empty(), Optional.empty(), false));
    }

    @Test
    void parses_grade_description() {
        assertThat(grade("Język polski", 587633)).satisfies(grade -> {
            assertThat(grade.value()).isEqualTo("np");
            assertThat(grade.description()).contains("nieprzygotowany");
            assertThat(grade.category()).isEqualTo("zeszyt ćwiczeń");
        });
    }

    @Test
    void parses_formative_assessment() {
        assertThat(grade("Matematyka", 49879)).satisfies(grade -> {
            assertThat(grade.formative()).isTrue();
            assertThat(grade.value()).isEqualTo("T");
            assertThat(grade.description()).contains("85%");
        });
    }

    @Test
    void parses_corrected_grade() {
        assertThat(grade("Matematyka", 3224658)).satisfies(grade -> {
            assertThat(grade.value()).isEqualTo("5");
            assertThat(grade.corrects()).contains("1 (Kartkówka)");
            assertThat(grade.formative()).isFalse();
        });
    }

    @Test
    void parses_comment() {
        assertThat(grade("Matematyka", 476731).comment()).contains("Komentarz testowy 5");
    }

    @Test
    void keeps_subject_without_grades() {
        assertThat(subject("Etyka").grades()).isEmpty();
    }

    @Test
    void assigns_grades_to_first_period_when_second_has_none() {
        assertThat(grades.subjects()).flatExtracting(SubjectGrades::grades)
                .extracting(Grade::period)
                .containsOnly(FIRST_PERIOD);
    }

    @Test
    void has_no_period_grades_when_marked_with_dash() {
        assertThat(grades.subjects()).allSatisfy(subject -> {
            assertThat(subject.firstPeriodGrade()).isEmpty();
            assertThat(subject.secondPeriodGrade()).isEmpty();
            assertThat(subject.finalGrade()).isEmpty();
        });
    }

    @Test
    void fails_on_page_without_grades_table() {
        assertThatThrownBy(() -> parser.parse("<div class=\"container static\"><h2 class=\"inside\">Brak dostępu</h2></div>"))
                .isInstanceOf(LibrusContentException.class);
    }

    private SubjectGrades subject(String name) {
        return grades.subjects().stream()
                .filter(subject -> subject.subject().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private Grade grade(String subjectName, long id) {
        return subject(subjectName).grades().stream()
                .filter(grade -> grade.id() == id)
                .findFirst()
                .orElseThrow();
    }
}
