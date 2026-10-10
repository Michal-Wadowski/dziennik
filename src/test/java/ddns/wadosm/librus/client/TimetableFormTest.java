package ddns.wadosm.librus.client;

import ddns.wadosm.librus.model.timetable.TimetableWeek;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

class TimetableFormTest {

    @Test
    void maps_key_and_week_to_form_fields_in_order() {
        TimetableForm form = new TimetableForm("tok/en=", new TimetableWeek(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 18)));

        assertThat(form.fields()).containsExactly(
                entry("requestkey", "tok/en="),
                entry("tydzien", "2026-10-12_2026-10-18"),
                entry("pokaz_zajecia_zsk", "on"),
                entry("pokaz_zajecia_ni", "on"));
    }
}
