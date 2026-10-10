package ddns.wadosm.librus.model.attendance;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class AttendanceTypeTest {

    @ParameterizedTest
    @CsvSource({"nb, ABSENCE", "u, EXCUSED_ABSENCE", "sp, LATE", "zw, RELEASED", "ob, UNKNOWN"})
    void maps_page_legend_mark(String mark, AttendanceType type) {
        assertThat(AttendanceType.fromMark(mark)).isEqualTo(type);
    }
}
