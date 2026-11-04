package ddns.wadosm.notify;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationStore {

    NotificationState load();

    void save(NotificationState state);

    @Serdeable
    record NotificationState(List<ActiveProblem> active) {

        public static final NotificationState NONE = new NotificationState(List.of());

        /** Serde leaves an empty list out of the JSON, so a saved {@link #NONE} reads back as null. */
        public NotificationState {
            active = Optional.ofNullable(active).orElseGet(List::of);
        }

        public Optional<ActiveProblem> of(Problem problem) {
            return active.stream().filter(active -> active.problem() == problem).findFirst();
        }
    }

    /**
     * @param lastNotifiedAt empty until the problem lasted long enough to be announced
     */
    @Serdeable
    record ActiveProblem(Problem problem, Instant since, int failedRuns, Optional<Instant> lastNotifiedAt) {
    }
}
