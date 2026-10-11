package ddns.wadosm.sync;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.store.Change;
import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.SyncItem;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static ddns.wadosm.store.DataKind.SCHEDULE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class SynchronizerTest {

    private static final String SEPTEMBER = "2026-09";
    private static final String OCTOBER = "2026-10";

    private final InMemoryDataStore store = new InMemoryDataStore();
    private final Synchronizer synchronizer = new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()),
            Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void adds_new_items() {
        SyncResult result = synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1"), item("b", OCTOBER, "1")));

        assertThat(result).isEqualTo(new SyncResult(SCHEDULE, 2, 0, 0, 0));
        assertThat(store.keys(SCHEDULE)).containsExactly("a", "b");
        assertThat(store.recordedChanges()).extracting(Change::key, Change::type)
                .containsExactly(tuple("a", ChangeType.ADDED), tuple("b", ChangeType.ADDED));
    }

    @Test
    void updates_changed_items_and_skips_unchanged() {
        synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1"), item("b", OCTOBER, "1")));

        SyncResult result = synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "2"), item("b", OCTOBER, "1")));

        assertThat(result).isEqualTo(new SyncResult(SCHEDULE, 0, 1, 0, 1));
        assertThat(store.recordedChanges().getLast()).satisfies(change -> {
            assertThat(change.key()).isEqualTo("a");
            assertThat(change.type()).isEqualTo(ChangeType.UPDATED);
            assertThat(change.data()).contains(announcement("2"));
        });
    }

    @Test
    void removes_items_missing_from_fetched_scope() {
        synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1"), item("b", OCTOBER, "1")));

        SyncResult result = synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1")));

        assertThat(result).isEqualTo(new SyncResult(SCHEDULE, 0, 0, 1, 1));
        assertThat(store.keys(SCHEDULE)).containsExactly("a");
        assertThat(store.recordedChanges().getLast()).satisfies(change -> {
            assertThat(change.type()).isEqualTo(ChangeType.REMOVED);
            assertThat(change.itemType()).isEqualTo(ItemType.ANNOUNCEMENT);
            assertThat(change.data()).isEmpty();
        });
    }

    @Test
    void keeps_items_of_scopes_not_fetched() {
        synchronizer.sync(SCHEDULE, Set.of(SEPTEMBER), List.of(item("september", SEPTEMBER, "1")));

        synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("october", OCTOBER, "1")));

        assertThat(store.keys(SCHEDULE)).containsExactlyInAnyOrder("september", "october");
    }

    @Test
    void writes_nothing_when_nothing_changed() {
        synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1")));

        SyncResult result = synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1")));

        assertThat(result).isEqualTo(new SyncResult(SCHEDULE, 0, 0, 0, 1));
        assertThat(store.writes()).isEqualTo(1);
    }

    @Test
    void keeps_first_of_duplicate_keys() {
        SyncResult result = synchronizer.sync(SCHEDULE, Set.of(OCTOBER), List.of(item("a", OCTOBER, "1"), item("a", OCTOBER, "2")));

        assertThat(result.added()).isEqualTo(1);
        assertThat(store.items(SCHEDULE)).singleElement().satisfies(stored -> assertThat(stored.data()).isEqualTo(announcement("1")));
    }

    private static SyncItem item(String key, String scope, String version) {
        return new SyncItem(key, scope, announcement(version));
    }

    private static Announcement announcement(String version) {
        return new Announcement("Tytuł", "Anna Nowak", LocalDate.of(2026, 10, 9), "Treść " + version);
    }
}
