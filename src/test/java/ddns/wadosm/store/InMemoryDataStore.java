package ddns.wadosm.store;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Test double keeping items and changes like {@link MongoDataStore} does, to check sync and serving without MongoDB.
 */
public class InMemoryDataStore implements DataStore {

    private final Map<DataKind, Map<String, StoredItem>> items = new LinkedHashMap<>();
    private final List<Change> changes = new ArrayList<>();
    private final List<StoredChange> storedChanges = new ArrayList<>();
    private int writes;

    @Override
    public Map<String, StoredHash> hashes(DataKind kind, Set<String> scopes) {
        return stored(kind).values().stream()
                .filter(item -> scopes.contains(item.scope()))
                .collect(Collectors.toMap(StoredItem::key, item -> new StoredHash(item.type(), item.hash())));
    }

    @Override
    public void write(DataKind kind, List<HashedItem> upserts, Set<String> removedKeys, List<Change> newChanges, Instant at) {
        writes++;
        upserts.forEach(upsert -> stored(kind).put(upsert.item().key(), new StoredItem(upsert.item().key(), kind, upsert.item().scope(),
                upsert.item().type(), upsert.item().data(), upsert.hash(),
                Optional.ofNullable(stored(kind).get(upsert.item().key())).map(StoredItem::firstSeenAt).orElse(at), at)));
        removedKeys.forEach(stored(kind)::remove);
        changes.addAll(newChanges);
        newChanges.forEach(change -> storedChanges.add(
                new StoredChange(change.kind(), change.key(), change.type(), change.itemType(), change.data(), at)));
    }

    @Override
    public List<StoredItem> items(DataKind kind) {
        return stored(kind).values().stream()
                .sorted(Comparator.comparing(StoredItem::key))
                .toList();
    }

    @Override
    public List<StoredItem> items(DataKind kind, Set<String> scopes) {
        return items(kind).stream()
                .filter(item -> scopes.contains(item.scope()))
                .toList();
    }

    @Override
    public List<StoredChange> changes(Instant since) {
        return storedChanges.reversed().stream()
                .filter(change -> !change.at().isBefore(since))
                .toList();
    }

    public Set<String> keys(DataKind kind) {
        return stored(kind).keySet();
    }

    public List<Change> recordedChanges() {
        return changes;
    }

    public int writes() {
        return writes;
    }

    private Map<String, StoredItem> stored(DataKind kind) {
        return items.computeIfAbsent(kind, unused -> new LinkedHashMap<>());
    }
}
