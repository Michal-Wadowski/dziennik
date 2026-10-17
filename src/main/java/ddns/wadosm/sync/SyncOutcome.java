package ddns.wadosm.sync;

import java.util.List;

/**
 * @param results  kinds synced
 * @param failures kinds that could not be read, each with what stopped it
 */
public record SyncOutcome(List<SyncResult> results, List<SyncFailure> failures) {
}
