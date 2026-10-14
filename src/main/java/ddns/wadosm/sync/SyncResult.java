package ddns.wadosm.sync;

import ddns.wadosm.store.DataKind;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record SyncResult(DataKind kind, int added, int updated, int removed, int unchanged) {
}
