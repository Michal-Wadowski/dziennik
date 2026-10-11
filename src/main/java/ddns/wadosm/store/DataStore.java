package ddns.wadosm.store;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Current state of collected data plus a log of its changes.
 */
public interface DataStore {

    /**
     * Stored items of the given scopes, by key.
     */
    Map<String, StoredHash> hashes(DataKind kind, Set<String> scopes);

    void write(DataKind kind, List<HashedItem> upserts, Set<String> removedKeys, List<Change> changes, Instant at);

    List<StoredItem> items(DataKind kind);

    /**
     * Items of the given scopes only.
     */
    List<StoredItem> items(DataKind kind, Set<String> scopes);

    /**
     * Changes made at or after the given time, newest first.
     */
    List<StoredChange> changes(Instant since);

    record HashedItem(SyncItem item, String hash) {
    }
}
