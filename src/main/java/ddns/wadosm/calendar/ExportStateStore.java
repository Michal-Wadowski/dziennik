package ddns.wadosm.calendar;

import java.time.Instant;
import java.util.Map;

/**
 * Remembers which calendar events were exported and with which content hash.
 */
public interface ExportStateStore {

    Map<String, String> exportedHashes();

    void exported(String eventId, String hash, Instant at);

    void removed(String eventId);
}
