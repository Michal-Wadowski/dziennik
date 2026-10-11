package ddns.wadosm.sync;

import ddns.wadosm.store.DataKind;

public record SyncResult(DataKind kind, int added, int updated, int removed, int unchanged) {
}
