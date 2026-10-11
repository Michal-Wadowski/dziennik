package ddns.wadosm.sync;

import ddns.wadosm.calendar.CalendarExporter;
import io.micronaut.context.annotation.Requires;
import io.micronaut.scheduling.annotation.Scheduled;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

/**
 * Runs the sync shortly after start and then periodically, followed by the calendar export when that is enabled.
 * Enabled per environment ("dziennik.sync.enabled"), so tests and plain context startups never fetch from Librus.
 */
@Singleton
@RequiredArgsConstructor
@Requires(property = "dziennik.sync.enabled", value = "true")
public class SyncJob {

    private final SyncService syncService;
    private final Optional<CalendarExporter> calendarExporter;

    @Scheduled(initialDelay = "${dziennik.sync.initial-delay}", fixedDelay = "${dziennik.sync.interval}")
    void run() {
        syncService.syncAll();
        calendarExporter.ifPresent(CalendarExporter::export);
    }
}
