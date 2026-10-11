package ddns.wadosm.api;

import ddns.wadosm.store.ItemType;
import io.micronaut.json.tree.JsonNode;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

/**
 * Collected item as served by the API.
 *
 * @param data the item content; generic JSON until per-type DTOs are introduced with filtering
 */
@Serdeable
public record ItemDto(String key, String scope, ItemType type, JsonNode data, Instant firstSeenAt, Instant updatedAt) {
}
