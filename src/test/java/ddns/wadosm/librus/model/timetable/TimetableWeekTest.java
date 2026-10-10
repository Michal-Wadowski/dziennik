package ddns.wadosm.librus.model.timetable;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class TimetableWeekTest {

    private static final TimetableWeek WEEK = new TimetableWeek(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 18));

    @Test
    void finds_monday_to_sunday_week_of_any_day() {
        assertThat(TimetableWeek.containing(LocalDate.of(2026, 10, 15))).isEqualTo(WEEK);
        assertThat(TimetableWeek.containing(LocalDate.of(2026, 10, 18))).isEqualTo(WEEK);
        assertThat(TimetableWeek.containing(LocalDate.of(2026, 10, 12))).isEqualTo(WEEK);
    }

    @Test
    void converts_to_and_from_form_value() {
        assertThat(WEEK.formValue()).isEqualTo("2026-10-12_2026-10-18");
        assertThat(TimetableWeek.fromFormValue("2026-10-12_2026-10-18")).isEqualTo(WEEK);
    }

    @Test
    void contains_its_days_only() {
        assertThat(WEEK.contains(LocalDate.of(2026, 10, 12))).isTrue();
        assertThat(WEEK.contains(LocalDate.of(2026, 10, 18))).isTrue();
        assertThat(WEEK.contains(LocalDate.of(2026, 10, 19))).isFalse();
    }

    @Test
    void moves_to_next_week() {
        assertThat(WEEK.next()).isEqualTo(new TimetableWeek(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)));
    }
}
