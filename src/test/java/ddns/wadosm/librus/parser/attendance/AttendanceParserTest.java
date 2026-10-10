package ddns.wadosm.librus.parser.attendance;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.parser.LibrusContentException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
class AttendanceParserTest {

    private final AttendanceParser parser = new AttendanceParser();
    private final Attendance attendance = parser.parse(RawResponses.read("przegladaj_nb/2026-10.html"));

    @Test
    void logs_all_entries() {
        log.info("{} attendance entries:\n{}", attendance.entries().size(), attendance.entries().stream()
                .map(AttendanceEntry::toString)
                .collect(Collectors.joining("\n")));

        assertThat(attendance.entries()).isNotEmpty();
    }

    @Test
    void parses_entry_from_tooltip() {
        assertThat(attendance.entries().getFirst()).isEqualTo(new AttendanceEntry(LocalDate.of(2026, 10, 6), 1, 5,
                AttendanceType.LATE, "sp", "spóźnienie", "Zajęcia z wychowawcą", "Zielińska Anna", "Zielińska Anna", false));
    }

    @Test
    void parses_all_entries_in_page_order() {
        assertThat(attendance.entries())
                .extracting(AttendanceEntry::date, AttendanceEntry::lessonNumber, AttendanceEntry::subject)
                .containsExactly(
                        tuple(LocalDate.of(2026, 10, 6), 5, "Zajęcia z wychowawcą"),
                        tuple(LocalDate.of(2026, 9, 29), 5, "Zajęcia z wychowawcą"),
                        tuple(LocalDate.of(2026, 9, 21), 1, "Informatyka"),
                        tuple(LocalDate.of(2026, 9, 21), 4, "Przyroda"));
    }

    @Test
    void parses_absence_page_without_entries() {
        String noAbsences = """
                <table class="center big decorated"><thead><tr><td>Data</td></tr></thead>
                <tr class="line1"><td class="center bolded" colspan="7">Okres 1</td></tr>
                <tr class="line1"><td>&nbsp;</td><td class="right"><strong>Suma za okres 1</strong></td></tr>
                </table>""";

        assertThat(parser.parse(noAbsences).entries()).isEmpty();
    }

    @Test
    void fails_on_page_without_attendance_table() {
        assertThatThrownBy(() -> parser.parse("<div class=\"container static\"><h2 class=\"inside\">Brak dostępu</h2></div>"))
                .isInstanceOf(LibrusContentException.class);
    }
}
