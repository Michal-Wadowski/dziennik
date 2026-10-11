package ddns.wadosm.store;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class DataKindTest {

    @ParameterizedTest
    @CsvSource({
            "SCHEDULE, 2026-09, true",
            "SCHEDULE, 2026-10-05_2026-10-11, false",
            "TIMETABLE, 2026-10-05_2026-10-11, true",
            "TIMETABLE, 2026-09, false",
            "GRADES, all, true",
            "GRADES, 2026-09, false",
            "SCHEDULE, 2026-9, false",
            "EVENTS, 2026-09, true",
            "EVENTS, all, false"})
    void recognizes_scope_of_its_format(DataKind kind, String scope, boolean expected) {
        assertThat(kind.hasScope(scope)).isEqualTo(expected);
    }
}
