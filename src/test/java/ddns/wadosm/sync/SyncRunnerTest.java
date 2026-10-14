package ddns.wadosm.sync;

import ddns.wadosm.calendar.CalendarExporter;
import ddns.wadosm.store.DataKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncRunnerTest {

    private static final Instant NOW = Instant.parse("2026-10-14T18:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final List<SyncResult> RESULTS = List.of(new SyncResult(DataKind.SCHEDULE, 1, 0, 0, 12));

    @Mock
    SyncService syncService;
    @Mock
    CalendarExporter exporter;

    @Test
    void no_sync_before_the_first_run() {
        SyncRunner runner = new SyncRunner(syncService, Optional.empty(), CLOCK);

        assertThat(runner.status().lastSyncAt()).isEmpty();
    }

    @Test
    void run_syncs_exports_and_records_the_time() {
        when(syncService.syncAll()).thenReturn(RESULTS);
        SyncRunner runner = new SyncRunner(syncService, Optional.of(exporter), CLOCK);

        SyncRunner.SyncStatus status = runner.run();

        assertThat(status.lastSyncAt()).contains(NOW);
        assertThat(status.results()).isEqualTo(RESULTS);
        assertThat(runner.status().lastSyncAt()).contains(NOW);
        verify(exporter).export();
    }

    @Test
    void failing_export_does_not_fail_the_sync() {
        when(syncService.syncAll()).thenReturn(RESULTS);
        when(exporter.export()).thenThrow(new IllegalStateException("connection closed"));
        SyncRunner runner = new SyncRunner(syncService, Optional.of(exporter), CLOCK);

        assertThat(runner.run().lastSyncAt()).contains(NOW);
    }
}
