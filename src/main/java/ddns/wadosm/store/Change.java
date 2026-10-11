package ddns.wadosm.store;

import java.util.Optional;

/**
 * @param json state after the change; missing for removals
 */
public record Change(DataKind kind, String key, ChangeType type, String itemType, Optional<String> json) {
}
