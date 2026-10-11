package ddns.wadosm.store;

import java.time.Instant;
import java.util.Optional;

/**
 * Logged change of an item.
 *
 * @param data state after the change; missing for removals
 */
public record StoredChange(DataKind kind, String key, ChangeType type, ItemType itemType, Optional<Record> data, Instant at) {
}
