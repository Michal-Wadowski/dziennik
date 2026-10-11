package ddns.wadosm.store;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Test double keeping items as their last written state, to check sync behaviour without MongoDB.
 */
public class InMemoryDataStore implements DataStore {

    private final Map<DataKind, Map<String, HashedItem>> items = new LinkedHashMap<>();
    private final List<Change> changes = new ArrayList<>();
    private int writes;

    @Override
    public Map<String, StoredHash> hashes(DataKind kind, Set<String> scopes) {
        return items(kind.ordinal(), kind).entrySet().stream()
                .filter(entry -> scopes.contains(entry.getValue().item().scope()))
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> new StoredHash(entry.getValue().item().type(), entry.getValue().hash())));
    }

    @Override
    public void write(DataKind kind, List<HashedItem> upserts, Set<String> removedKeys, List<Change> newChanges, Instant at) {
        writes++;
        upserts.forEach(upsert -> items(kind.ordinal(), kind).put(upsert.item().key(), upsert));
        removedKeys.forEach(items(kind.ordinal(), kind)::remove);
        changes.addAll(newChanges);
    }

    @Override
    public List<Map<String, Object>> items(DataKind kind) {
        return items(kind.ordinal(), kind).values().stream()
                .map(item -> Map.<String, Object>of("_id", item.item().key(), "data", item.item().json()))
                .toList();
    }

    @Override
    public List<Map<String, Object>> changes(Optional<Instant> since) {
        return changes.stream()
                .map(change -> Map.<String, Object>of("key", change.key(), "change", change.type().name()))
                .toList();
    }

    public Set<String> keys(DataKind kind) {
        return items(kind.ordinal(), kind).keySet();
    }

    public List<Change> recordedChanges() {
        return changes;
    }

    public int writes() {
        return writes;
    }

    private Map<String, HashedItem> items(int ignored, DataKind kind) {
        return items.computeIfAbsent(kind, unused -> new LinkedHashMap<>());
    }
}
