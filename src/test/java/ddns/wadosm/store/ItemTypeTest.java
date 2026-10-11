package ddns.wadosm.store;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.schedule.TimeRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemTypeTest {

    @Test
    void finds_type_of_model() {
        assertThat(ItemType.of(new Announcement("Tytuł", "Anna Nowak", LocalDate.of(2026, 10, 9), "Treść")))
                .isEqualTo(ItemType.ANNOUNCEMENT);
    }

    @Test
    void rejects_model_that_is_not_stored() {
        assertThatThrownBy(() -> ItemType.of(new TimeRange(LocalTime.NOON, LocalTime.MIDNIGHT)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reads_stored_enum_name_and_older_class_name() {
        assertThat(ItemType.fromStored("SUBJECT_SUMMARY")).isEqualTo(ItemType.SUBJECT_SUMMARY);
        assertThat(ItemType.fromStored("SubjectSummary")).isEqualTo(ItemType.SUBJECT_SUMMARY);
    }

    @Test
    void binds_every_type_to_its_own_model() {
        assertThat(ItemType.values()).extracting(ItemType::modelClass).doesNotHaveDuplicates();
    }
}
