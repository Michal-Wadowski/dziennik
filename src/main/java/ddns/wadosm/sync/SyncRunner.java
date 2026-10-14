package ddns.wadosm.sync;

import ddns.wadosm.calendar.CalendarExporter;
import io.micronaut.context.annotation.Requires;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

/**
 * One sync with Librus followed by the calendar export, for both the periodic job and a refresh asked for by hand. Runs
 * one at a time: a refresh during the periodic run waits for it rather than logging in to Librus a second time. A
 * failing export does not fail the sync, whose data is already stored.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
@Requires(property = "dziennik.sync.enabled", value = "true")
public class SyncRunner {

    private final SyncService syncService;
    private final Optional<CalendarExporter> calendarExporter;
    private final Clock clock;
    private final ReentrantLock running = new ReentrantLock();
    private final AtomicReference<Instant> lastSyncAt = new AtomicReference<>();

    public SyncStatus run() {
        running.lock();
        try {
            List<SyncResult> results = syncService.syncAll();
            lastSyncAt.set(clock.instant());
            calendarExporter.ifPresent(this::export);
            return new SyncStatus(Optional.ofNullable(lastSyncAt.get()), results);
        } finally {
            running.unlock();
        }
    }

    public SyncStatus status() {
        return new SyncStatus(Optional.ofNullable(lastSyncAt.get()), List.of());
    }

    private void export(CalendarExporter exporter) {
        try {
            exporter.export();
        } catch (RuntimeException e) {
            log.warn("Calendar export failed, retried on the next sync", e);
        }
    }

    /**
     * @param lastSyncAt when Librus was last read, empty before the first sync since start
     * @param results    per kind; empty when only the status was asked for
     */
    @Serdeable
    public record SyncStatus(Optional<Instant> lastSyncAt, List<SyncResult> results) {
    }
}
