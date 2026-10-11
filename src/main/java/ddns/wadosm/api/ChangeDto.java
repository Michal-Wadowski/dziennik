package ddns.wadosm.api;

import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.ItemType;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.json.tree.JsonNode;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

/**
 * @param data item content after the change; missing for removals
 */
@Serdeable
public record ChangeDto(DataKind kind, String key, ChangeType change, ItemType type, @Nullable JsonNode data, Instant at) {
}
