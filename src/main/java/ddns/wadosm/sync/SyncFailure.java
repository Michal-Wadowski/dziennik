package ddns.wadosm.sync;

import ddns.wadosm.store.DataKind;

public record SyncFailure(DataKind kind, RuntimeException error) {
}
