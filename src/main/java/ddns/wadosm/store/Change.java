package ddns.wadosm.store;

import java.util.Optional;

/**
 * @param data state after the change; missing for removals
 */
public record Change(DataKind kind, String key, ChangeType type, ItemType itemType, Optional<Record> data) {
}
