package ddns.wadosm.api;

import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataControllerTest {

    private static final List<Map<String, Object>> GRADES = List.of(Map.of("_id", "grade:1"));

    @Mock
    DataStore store;

    private DataController controller;

    @BeforeEach
    void setUp() {
        controller = new DataController(store);
    }

    @Test
    void serves_all_kinds_by_collection_name() {
        when(store.items(any())).thenReturn(List.of());
        when(store.items(DataKind.GRADES)).thenReturn(GRADES);

        Map<String, List<Map<String, Object>>> all = controller.all();

        assertThat(all).containsOnlyKeys("schedule", "timetable", "announcements", "grades", "attendance", "inbox");
        assertThat(all.get("grades")).isEqualTo(GRADES);
    }

    @Test
    void serves_one_kind() {
        when(store.items(DataKind.GRADES)).thenReturn(GRADES);
        List<Map<String, Object>> body = controller.ofKind("grades").body();

        assertThat(body).isEqualTo(GRADES);
    }

    @Test
    void answers_not_found_for_unknown_kind() {
        assertThat(controller.ofKind("unknown").code()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
    }

    @Test
    void passes_since_to_changes() {
        controller.changes("2026-10-10T00:00:00Z");

        verify(store).changes(Optional.of(Instant.parse("2026-10-10T00:00:00Z")));
    }
}
