package ddns.wadosm.librus.client;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

class ScheduleFormTest {

    @Test
    void mapsKeyMonthAndYearToFormFieldsInOrder() {
        ScheduleForm form = new ScheduleForm("tok/en=", YearMonth.of(2026, 3));

        assertThat(form.fields()).containsExactly(entry("requestkey", "tok/en="), entry("miesiac", "3"), entry("rok", "2026"));
    }
}
