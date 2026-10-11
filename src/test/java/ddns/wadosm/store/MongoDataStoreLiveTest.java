package ddns.wadosm.store;

import com.mongodb.client.MongoClient;
import io.micronaut.context.annotation.Property;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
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
    private static final SyncItem ITEM = new SyncItem("event:1", "2026-10", "LessonEvent", "{\"date\":\"2026-10-02\",\"subject\":\"Historia\"}");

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
        store.write(DataKind.SCHEDULE, List.of(new DataStore.HashedItem(ITEM, "h1")), Set.of(),
                List.of(new Change(DataKind.SCHEDULE, ITEM.key(), ChangeType.ADDED, ITEM.type(), Optional.of(ITEM.json()))), AT);

        assertThat(store.hashes(DataKind.SCHEDULE, Set.of("2026-10"))).containsEntry("event:1", new StoredHash("LessonEvent", "h1"));
        assertThat(store.hashes(DataKind.SCHEDULE, Set.of("2026-09"))).isEmpty();
        Map<String, Object> stored = store.items(DataKind.SCHEDULE).getFirst();
        assertThat(stored).containsEntry("_id", "event:1").containsEntry("firstSeenAt", AT.toString());
        assertThat(stored.get("data")).isInstanceOfSatisfying(Map.class, data -> assertThat(data.get("subject")).isEqualTo("Historia"));

        store.write(DataKind.SCHEDULE, List.of(), Set.of("event:1"),
                List.of(new Change(DataKind.SCHEDULE, ITEM.key(), ChangeType.REMOVED, ITEM.type(), Optional.empty())), AT.plusSeconds(60));

        assertThat(store.items(DataKind.SCHEDULE)).isEmpty();
        assertThat(store.changes(Optional.empty())).extracting(change -> change.get("change")).containsExactly("REMOVED", "ADDED");
        assertThat(store.changes(Optional.of(AT.plusSeconds(30)))).hasSize(1);
    }

    @Test
    void keeps_first_seen_time_on_update() {
        store.write(DataKind.SCHEDULE, List.of(new DataStore.HashedItem(ITEM, "h1")), Set.of(), List.of(), AT);

        store.write(DataKind.SCHEDULE, List.of(new DataStore.HashedItem(ITEM, "h2")), Set.of(), List.of(), AT.plusSeconds(3600));

        assertThat(store.items(DataKind.SCHEDULE).getFirst())
                .containsEntry("firstSeenAt", AT.toString())
                .containsEntry("updatedAt", AT.plusSeconds(3600).toString())
                .containsEntry("hash", "h2");
    }
}
