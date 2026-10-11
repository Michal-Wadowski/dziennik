package ddns.wadosm.store;

import com.mongodb.client.MongoClient;
import ddns.wadosm.librus.model.announcement.Announcement;
import io.micronaut.context.annotation.Property;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs against the real MongoDB from .librus/secrets.yml, in a throwaway database dropped after each test.
 */
@Tag("live")
@MicronautTest(propertySources = "file:.librus/secrets.yml")
@Property(name = "dziennik.mongodb.database", value = MongoDataStoreLiveTest.TEST_DATABASE)
class MongoDataStoreLiveTest {

    static final String TEST_DATABASE = "dziennik_test";
    private static final Instant AT = Instant.parse("2026-10-10T10:00:00Z");
    private static final Announcement ANNOUNCEMENT = new Announcement("Wycieczka", "Anna Nowak", LocalDate.of(2026, 10, 2), "Treść");
    private static final SyncItem ITEM = new SyncItem("announcement:1", "all", ANNOUNCEMENT);

    @Inject
    MongoDataStore store;

    @Inject
    MongoClient client;

    @AfterEach
    void dropTestDatabase() {
        client.getDatabase(TEST_DATABASE).drop();
    }

    @Test
    void writes_reads_and_removes_items_with_changes() {
        store.write(DataKind.ANNOUNCEMENTS, List.of(new DataStore.HashedItem(ITEM, "h1")), Set.of(),
                List.of(new Change(DataKind.ANNOUNCEMENTS, ITEM.key(), ChangeType.ADDED, ITEM.type(), Optional.of(ANNOUNCEMENT))), AT);

        assertThat(store.hashes(DataKind.ANNOUNCEMENTS, Set.of("all")))
                .containsEntry("announcement:1", new StoredHash(ItemType.ANNOUNCEMENT, "h1"));
        assertThat(store.hashes(DataKind.ANNOUNCEMENTS, Set.of("2026-09"))).isEmpty();
        assertThat(store.items(DataKind.ANNOUNCEMENTS, Set.of("all"))).hasSize(1);
        assertThat(store.items(DataKind.ANNOUNCEMENTS, Set.of("2026-09"))).isEmpty();
        assertThat(store.items(DataKind.ANNOUNCEMENTS)).containsExactly(
                new StoredItem("announcement:1", DataKind.ANNOUNCEMENTS, "all", ItemType.ANNOUNCEMENT, ANNOUNCEMENT, "h1", AT, AT));

        store.write(DataKind.ANNOUNCEMENTS, List.of(), Set.of(ITEM.key()),
                List.of(new Change(DataKind.ANNOUNCEMENTS, ITEM.key(), ChangeType.REMOVED, ITEM.type(), Optional.empty())), AT.plusSeconds(60));

        assertThat(store.items(DataKind.ANNOUNCEMENTS)).isEmpty();
        assertThat(store.changes(AT)).extracting(StoredChange::type).containsExactly(ChangeType.REMOVED, ChangeType.ADDED);
        assertThat(store.changes(AT.plusSeconds(30))).singleElement()
                .satisfies(change -> assertThat(change.data()).isEmpty());
        assertThat(store.changes(AT).getLast().data()).contains(ANNOUNCEMENT);
    }

    @Test
    void keeps_first_seen_time_on_update() {
        store.write(DataKind.ANNOUNCEMENTS, List.of(new DataStore.HashedItem(ITEM, "h1")), Set.of(), List.of(), AT);

        store.write(DataKind.ANNOUNCEMENTS, List.of(new DataStore.HashedItem(ITEM, "h2")), Set.of(), List.of(), AT.plusSeconds(3600));

        assertThat(store.items(DataKind.ANNOUNCEMENTS).getFirst()).satisfies(item -> {
            assertThat(item.firstSeenAt()).isEqualTo(AT);
            assertThat(item.updatedAt()).isEqualTo(AT.plusSeconds(3600));
            assertThat(item.hash()).isEqualTo("h2");
        });
    }
}
