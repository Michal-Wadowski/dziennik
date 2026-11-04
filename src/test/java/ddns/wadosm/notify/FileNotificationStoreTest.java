package ddns.wadosm.notify;

import ddns.wadosm.notify.NotificationStore.ActiveProblem;
import ddns.wadosm.notify.NotificationStore.NotificationState;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class FileNotificationStoreTest {

    private static final Instant SINCE = Instant.parse("2026-10-17T08:00:00Z");

    @TempDir
    Path tempDir;

    @Test
    void nothing_active_before_the_first_save() {
        assertThat(store(tempDir.resolve("notifications.json")).load()).isEqualTo(NotificationState.NONE);
    }

    @Test
    void loads_what_was_saved() {
        FileNotificationStore store = store(tempDir.resolve("nested/notifications.json"));
        NotificationState state = new NotificationState(List.of(
                new ActiveProblem(Problem.LOGIN, SINCE, 2, Optional.empty()),
                new ActiveProblem(Problem.CALENDAR, SINCE, 3, Optional.of(SINCE))));

        store.save(state);

        assertThat(store.load()).isEqualTo(state);
    }

    @Test
    void loads_a_saved_empty_state() {
        FileNotificationStore store = store(tempDir.resolve("notifications.json"));

        store.save(NotificationState.NONE);

        assertThat(store.load().of(Problem.LOGIN)).isEmpty();
    }

    @Test
    void an_unreadable_file_means_nothing_active() throws IOException {
        Path file = tempDir.resolve("notifications.json");
        Files.writeString(file, "{not json");

        assertThat(store(file).load()).isEqualTo(NotificationState.NONE);
    }

    private static FileNotificationStore store(Path file) {
        return new FileNotificationStore(ObjectMapper.getDefault(), new NotifyProperties(false, "token", "#ai", "app", file.toString()));
    }
}
