package ddns.wadosm.sync;

import ddns.wadosm.calendar.ExportResult;
import ddns.wadosm.librus.auth.LibrusLoginException;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.notify.Problem;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.sync.SyncProblems.ExportAttempt;
import org.junit.jupiter.api.Test;

import java.io.UncheckedIOException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SyncProblemsTest {

    private static final SyncOutcome ALL_SYNCED = new SyncOutcome(List.of(), List.of());

    @Test
    void failures_are_grouped_by_their_problem() {
        SyncOutcome outcome = new SyncOutcome(List.of(), List.of(
                new SyncFailure(DataKind.GRADES, new LibrusContentException("No current grades table in page")),
                new SyncFailure(DataKind.ATTENDANCE, new LibrusContentException("No attendance table in page")),
                new SyncFailure(DataKind.INBOX, new IllegalStateException("Read timeout"))));

        assertThat(SyncProblems.of(outcome, Optional.empty())).isEqualTo(Map.of(
                Problem.PAGE_CHANGED, "grades: No current grades table in page; attendance: No attendance table in page",
                Problem.FETCH, "inbox: Read timeout"));
    }

    @Test
    void a_wrapped_login_failure_is_still_a_login_problem() {
        RuntimeException wrapped = new IllegalStateException("sync", new LibrusLoginException("Login rejected"));

        assertThat(SyncProblems.problemOf(wrapped)).isEqualTo(Problem.LOGIN);
        assertThat(SyncProblems.problemOf(new UncheckedIOException(new IOException("reset")))).isEqualTo(Problem.FETCH);
    }

    @Test
    void a_failed_export_or_unsaved_events_are_a_calendar_problem() {
        assertThat(SyncProblems.of(ALL_SYNCED, Optional.of(new ExportAttempt(Optional.empty(), Optional.of("Connection closed")))))
                .isEqualTo(Map.of(Problem.CALENDAR, "Connection closed"));
        assertThat(SyncProblems.of(ALL_SYNCED, Optional.of(new ExportAttempt(Optional.of(new ExportResult(1, 0, 4, 2)), Optional.empty()))))
                .isEqualTo(Map.of(Problem.CALENDAR, "2 wydarzeń nie zapisano"));
    }

    @Test
    void no_problems_when_everything_worked() {
        assertThat(SyncProblems.of(ALL_SYNCED, Optional.of(new ExportAttempt(Optional.of(new ExportResult(1, 0, 4, 0)), Optional.empty()))))
                .isEmpty();
    }
}
