package ddns.wadosm.sync;

import ddns.wadosm.calendar.ExportResult;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.notify.Problem;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Problems found in one run, with a short description of each for the notification.
 */
final class SyncProblems {

    private SyncProblems() {
    }

    static Map<Problem, String> of(SyncOutcome sync, Optional<ExportAttempt> export) {
        Map<Problem, String> problems = sync.failures().stream()
                .collect(Collectors.groupingBy(failure -> problemOf(failure.error()), () -> new EnumMap<>(Problem.class),
                        Collectors.mapping(SyncProblems::describe, Collectors.joining("; "))));
        export.flatMap(ExportAttempt::problem).ifPresent(detail -> problems.put(Problem.CALENDAR, detail));
        return problems;
    }

    // The cause chain is searched, as a failure may be wrapped on its way up
    static Problem problemOf(Throwable error) {
        return Stream.iterate(error, cause -> cause != null, Throwable::getCause)
                .flatMap(cause -> cause instanceof LibrusLoginException ? Stream.of(Problem.LOGIN)
                        : cause instanceof LibrusContentException ? Stream.of(Problem.PAGE_CHANGED)
                        : Stream.empty())
                .findFirst()
                .orElse(Problem.FETCH);
    }

    private static String describe(SyncFailure failure) {
        return failure.kind().collection() + ": " + message(failure.error());
    }

    static String message(Throwable error) {
        return Optional.ofNullable(error.getMessage()).orElse(error.getClass().getSimpleName());
    }

    /**
     * @param result empty when the export failed as a whole
     */
    record ExportAttempt(Optional<ExportResult> result, Optional<String> error) {

        Optional<String> problem() {
            return error.or(() -> result.filter(exported -> exported.failed() > 0)
                    .map(exported -> exported.failed() + " wydarzeń nie zapisano"));
        }
    }
}
