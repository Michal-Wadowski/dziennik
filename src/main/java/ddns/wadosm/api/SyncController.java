package ddns.wadosm.api;

import ddns.wadosm.sync.SyncRunner;
import ddns.wadosm.sync.SyncRunner.SyncStatus;
import io.micronaut.context.annotation.Requires;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

/**
 * Sync with Librus on request (the app's "Odśwież"), and when it last happened. Answers only where sync is enabled.
 */
@Controller("/api/sync")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
@Requires(bean = SyncRunner.class)
public class SyncController {

    private final SyncRunner runner;

    /** Reads Librus now; takes a few seconds, longer when the periodic sync is already running. */
    @Post
    public SyncStatus sync() {
        return runner.run();
    }

    @Get
    public SyncStatus status() {
        return runner.status();
    }
}
