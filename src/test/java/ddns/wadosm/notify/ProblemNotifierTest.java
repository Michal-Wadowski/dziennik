package ddns.wadosm.notify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProblemNotifierTest {

    private static final Instant START = Instant.parse("2026-10-17T08:00:00Z");
    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final String APP = "http://192.168.0.52/dziennik/";
    private static final Map<Problem, String> PAGE_CHANGED = Map.of(Problem.PAGE_CHANGED, "grades: No current grades table in page");
    private static final Map<Problem, String> LOGIN = Map.of(Problem.LOGIN, "Login rejected");
    private static final Map<Problem, String> NONE = Map.of();

    @Mock
    SlackClient slack;
    @Mock
    Clock clock;

    private ProblemNotifier notifier;

    @BeforeEach
    void setUp() {
        lenient().when(clock.getZone()).thenReturn(WARSAW);
        NotifyProperties properties = new NotifyProperties(true, "token", "#ai", APP, "state.json");
        notifier = new ProblemNotifier(slack, new InMemoryNotificationStore(), properties, clock);
    }

    @Test
    void one_message_when_a_problem_starts_with_its_details_and_a_link() {
        when(clock.instant()).thenReturn(START, START.plus(Duration.ofHours(1)));

        notifier.report(PAGE_CHANGED);
        notifier.report(PAGE_CHANGED);

        assertThat(sent(1).getFirst()).contains("🔴 Dziennik: zmienił się format stron Librusa", "No current grades table", APP);
    }

    @Test
    void a_passing_problem_is_not_announced() {
        when(clock.instant()).thenReturn(START, START.plus(Duration.ofHours(1)), START.plus(Duration.ofHours(2)));

        notifier.report(LOGIN);
        notifier.report(NONE);
        notifier.report(LOGIN);

        verify(slack, never()).send(anyString());
    }

    @Test
    void a_lasting_problem_is_announced_once_it_lasts_enough_runs() {
        when(clock.instant()).thenReturn(START, START.plus(Duration.ofHours(1)), START.plus(Duration.ofHours(2)));

        for (int run = 0; run < 3; run++) {
            notifier.report(LOGIN);
        }

        assertThat(sent(1).getFirst()).startsWith("🔴 Dziennik: nie można zalogować się do Librusa");
    }

    @Test
    void reminder_at_most_once_a_day_while_it_lasts() {
        when(clock.instant()).thenReturn(START, START.plus(Duration.ofHours(23)), START.plus(Duration.ofHours(24)),
                START.plus(Duration.ofHours(30)));

        for (int run = 0; run < 4; run++) {
            notifier.report(PAGE_CHANGED);
        }

        assertThat(sent(2).get(1)).startsWith("⏰ Dziennik: nadal zmienił się format").contains("od 17.10 10:00");
    }

    @Test
    void recovery_is_announced_once_and_only_after_an_announced_problem() {
        when(clock.instant()).thenReturn(START);

        notifier.report(NONE);
        verify(slack, never()).send(anyString());

        notifier.report(PAGE_CHANGED);
        notifier.report(NONE);
        notifier.report(NONE);

        assertThat(sent(2).get(1)).startsWith("✅ Dziennik: strony Librusa znowu się wczytują (problem od 17.10 10:00)");
    }

    @Test
    void page_problems_stay_open_while_the_login_fails() {
        when(clock.instant()).thenReturn(START);

        notifier.report(PAGE_CHANGED);
        notifier.report(LOGIN);
        notifier.report(NONE);

        assertThat(sent(2).get(1)).startsWith("✅ Dziennik: strony Librusa");
    }

    @Test
    void problems_of_one_run_go_out_in_one_message() {
        when(clock.instant()).thenReturn(START);
        Map<Problem, String> both = Map.of(Problem.PAGE_CHANGED, "grades: changed", Problem.CALENDAR, "nope");

        for (int run = 0; run < Problem.CALENDAR.failedRunsBeforeNotice(); run++) {
            notifier.report(both);
        }
        notifier.report(NONE);

        assertThat(sent(3).get(2)).contains("strony Librusa znowu się wczytują", "eksport do Kalendarza Google znowu działa");
    }

    @Test
    void long_details_are_shortened() {
        when(clock.instant()).thenReturn(START);

        notifier.report(Map.of(Problem.PAGE_CHANGED, "x".repeat(ProblemNotifier.MAX_DETAIL_LENGTH * 2)));

        assertThat(sent(1).getFirst()).contains("x".repeat(ProblemNotifier.MAX_DETAIL_LENGTH) + "…\n");
    }

    private List<String> sent(int count) {
        ArgumentCaptor<String> messages = ArgumentCaptor.captor();
        verify(slack, times(count)).send(messages.capture());
        return messages.getAllValues();
    }
}
