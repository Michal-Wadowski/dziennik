package ddns.wadosm.notify;

import ddns.wadosm.notify.NotificationStore.ActiveProblem;
import ddns.wadosm.notify.NotificationStore.NotificationState;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Deduplicated problem notifications on Slack: one message when a problem has lasted long enough, at most one reminder a
 * day while it lasts, one message when it is gone. Everything found in one run goes out as a single message.
 */
@Singleton
@RequiredArgsConstructor
public class ProblemNotifier {

    static final Duration REMINDER_INTERVAL = Duration.ofDays(1);
    static final int MAX_DETAIL_LENGTH = 300;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d.MM HH:mm");
    private static final String ELLIPSIS = "…";

    private final SlackClient slack;
    private final NotificationStore store;
    private final NotifyProperties properties;
    private final Clock clock;

    /**
     * @param current every problem of this run with its details; a problem missing here is gone
     */
    public void report(Map<Problem, String> current) {
        Instant now = clock.instant();
        NotificationState state = store.load();
        List<Step> steps = Arrays.stream(Problem.values())
                .map(problem -> step(problem, state.of(problem), Optional.ofNullable(current.get(problem)),
                        current.containsKey(Problem.LOGIN), now))
                .toList();
        List<String> lines = steps.stream().flatMap(step -> step.message().stream()).toList();
        if (!lines.isEmpty()) {
            slack.send(String.join("\n", lines) + "\n" + properties.appUrl());
        }
        NotificationState next = new NotificationState(steps.stream().flatMap(step -> step.active().stream()).toList());
        if (!next.equals(state)) {
            store.save(next);
        }
    }

    private Step step(Problem problem, Optional<ActiveProblem> active, Optional<String> detail, boolean loginFails, Instant now) {
        if (detail.isPresent()) {
            ActiveProblem failing = active
                    .map(was -> new ActiveProblem(problem, was.since(), was.failedRuns() + 1, was.lastNotifiedAt()))
                    .orElseGet(() -> new ActiveProblem(problem, now, 1, Optional.empty()));
            return failing(failing, shorten(detail.get()), now);
        }
        if (active.isPresent() && problem.needsLogin() && loginFails) {
            return new Step(active, Optional.empty());
        }
        return new Step(Optional.empty(), active
                .filter(was -> was.lastNotifiedAt().isPresent())
                .map(was -> "✅ Dziennik: " + problem.recoveredLabel() + " (problem od " + format(was.since()) + ")"));
    }

    private Step failing(ActiveProblem problem, String detail, Instant now) {
        String label = problem.problem().label();
        if (problem.lastNotifiedAt().isEmpty()) {
            return problem.failedRuns() < problem.problem().failedRunsBeforeNotice()
                    ? new Step(Optional.of(problem), Optional.empty())
                    : notified(problem, now, "🔴 Dziennik: " + label + " — " + detail);
        }
        return now.isBefore(problem.lastNotifiedAt().get().plus(REMINDER_INTERVAL))
                ? new Step(Optional.of(problem), Optional.empty())
                : notified(problem, now, "⏰ Dziennik: nadal " + label + " (od " + format(problem.since()) + ") — " + detail);
    }

    private static Step notified(ActiveProblem problem, Instant now, String message) {
        return new Step(Optional.of(new ActiveProblem(problem.problem(), problem.since(), problem.failedRuns(), Optional.of(now))),
                Optional.of(message));
    }

    private String format(Instant at) {
        return WHEN.format(at.atZone(clock.getZone()));
    }

    private static String shorten(String detail) {
        return detail.length() <= MAX_DETAIL_LENGTH ? detail : detail.substring(0, MAX_DETAIL_LENGTH) + ELLIPSIS;
    }

    private record Step(Optional<ActiveProblem> active, Optional<String> message) {
    }
}
