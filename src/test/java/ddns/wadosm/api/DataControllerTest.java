package ddns.wadosm.api;

import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.service.DataService;
import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.StoredChange;
import ddns.wadosm.store.StoredItem;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataControllerTest {

    private static final Instant NOW = Instant.parse("2026-10-11T10:00:00Z");
    private static final Instant FIRST_SEEN = Instant.parse("2026-10-10T10:00:00Z");
    private static final SubjectGrade MATH_GRADE = new SubjectGrade("Matematyka", new Grade(1, 1, "5", Optional.empty(), "Kartkówka",
            LocalDate.of(2026, 10, 8), "Kamiński Piotr", "Kamiński Piotr", Optional.empty(), Optional.empty(), false));
    private static final StoredItem GRADE = new StoredItem("grade:1", DataKind.GRADES, "all", ItemType.SUBJECT_GRADE, MATH_GRADE,
            "internal-hash", FIRST_SEEN, NOW);

    @Mock
    DataStore store;

    private DataController controller;

    @BeforeEach
    void setUp() {
        controller = new DataController(new DataService(store, Clock.fixed(NOW, ZoneOffset.UTC)),
                new DataDtos(new ItemCodec(ObjectMapper.getDefault())));
    }

    @Test
    void serves_all_kinds_keyed_by_enum() {
        when(store.items(any())).thenReturn(List.of());
        when(store.items(DataKind.GRADES)).thenReturn(List.of(GRADE));

        assertThat(controller.all(null))
                .containsOnlyKeys(DataKind.values())
                .hasEntrySatisfying(DataKind.GRADES, items -> assertThat(items).extracting(ItemDto::key).containsExactly("grade:1"));
    }

    @Test
    void maps_stored_item_to_dto_without_storage_details() {
        when(store.items(DataKind.GRADES)).thenReturn(List.of(GRADE));

        ItemDto item = controller.ofKind(DataKind.GRADES, null).getFirst();

        assertThat(item.key()).isEqualTo("grade:1");
        assertThat(item.scope()).isEqualTo("all");
        assertThat(item.type()).isEqualTo(ItemType.SUBJECT_GRADE);
        assertThat(item.firstSeenAt()).isEqualTo(FIRST_SEEN);
        assertThat(item.updatedAt()).isEqualTo(NOW);
        assertThat(item.data().get("subject").getStringValue()).isEqualTo("Matematyka");
        assertThat(item.data().get("grade").get("value").getStringValue()).isEqualTo("5");
    }

    @Test
    void serves_changes_of_given_period() {
        when(store.changes(NOW.minus(Duration.ofHours(12)))).thenReturn(List.of(
                new StoredChange(DataKind.GRADES, "grade:1", ChangeType.UPDATED, ItemType.SUBJECT_GRADE, Optional.of(MATH_GRADE), NOW),
                new StoredChange(DataKind.GRADES, "grade:2", ChangeType.REMOVED, ItemType.SUBJECT_GRADE, Optional.empty(), NOW)));

        List<ChangeDto> changes = controller.changes(Duration.ofHours(12));

        assertThat(changes).extracting(ChangeDto::key, ChangeDto::change, ChangeDto::type)
                .containsExactly(tuple("grade:1", ChangeType.UPDATED, ItemType.SUBJECT_GRADE),
                        tuple("grade:2", ChangeType.REMOVED, ItemType.SUBJECT_GRADE));
        assertThat(changes.getFirst().data().get("subject").getStringValue()).isEqualTo("Matematyka");
        assertThat(changes.getLast().data()).isNull();
    }
}
