package ddns.wadosm.sync;

import ddns.wadosm.store.Change;
import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.DataStore.HashedItem;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.StoredHash;
import ddns.wadosm.store.SyncItem;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Brings stored data of a kind in line with freshly fetched items: adds new, updates changed and removes missing ones,
 * logging every change. Only stored items within the fetched scopes can be removed.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class Synchronizer {

    private final DataStore store;
    private final ItemCodec codec;
    private final Clock clock;

    public SyncResult sync(DataKind kind, Set<String> scopes, List<SyncItem> fetched) {
        Map<String, HashedItem> current = unique(kind, fetched);
        Map<String, StoredHash> stored = store.hashes(kind, scopes);

        List<HashedItem> upserts = new ArrayList<>();
        List<Change> changes = new ArrayList<>();
        int unchanged = 0;
        for (HashedItem item : current.values()) {
            Optional<StoredHash> previous = Optional.ofNullable(stored.get(item.item().key()));
            if (previous.filter(storedHash -> storedHash.hash().equals(item.hash())).isPresent()) {
                unchanged++;
            } else {
                upserts.add(item);
                changes.add(change(kind, item, previous.isPresent() ? ChangeType.UPDATED : ChangeType.ADDED));
            }
        }
        Set<String> removed = stored.keySet().stream()
                .filter(key -> !current.containsKey(key))
                .collect(Collectors.toSet());
        removed.forEach(key -> changes.add(new Change(kind, key, ChangeType.REMOVED, stored.get(key).itemType(), Optional.empty())));

        if (!changes.isEmpty()) {
            store.write(kind, upserts, removed, changes, Instant.now(clock));
        }
        int added = (int) changes.stream().filter(change -> change.type() == ChangeType.ADDED).count();
        return new SyncResult(kind, added, upserts.size() - added, removed.size(), unchanged);
    }

    // Two fetched items with one key would overwrite each other; the first one is kept
    private Map<String, HashedItem> unique(DataKind kind, List<SyncItem> fetched) {
        Map<String, HashedItem> unique = new LinkedHashMap<>();
        fetched.forEach(item -> {
            if (unique.putIfAbsent(item.key(), new HashedItem(item, codec.contentHash(item.data()))) != null) {
                log.warn("Duplicate {} key {}, keeping the first item", kind, item.key());
            }
        });
        return unique;
    }

    private static Change change(DataKind kind, HashedItem item, ChangeType type) {
        return new Change(kind, item.item().key(), type, item.item().type(), Optional.of(item.item().data()));
    }
}
