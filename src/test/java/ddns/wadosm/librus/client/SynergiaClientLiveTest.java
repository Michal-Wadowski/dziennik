package ddns.wadosm.librus.client;

import ddns.wadosm.librus.session.SessionStore;
import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Calls every live synergia endpoint with the stored session. Models are placeholders for now,
 * so it verifies the pages are reachable (and the schedule CSRF flow works); set breakpoints to inspect pages.
 */
@Slf4j
@Tag("live")
@MicronautTest
class SynergiaClientLiveTest {

    @Inject
    SessionStore sessionStore;

    @Inject
    SynergiaClient client;

    @BeforeEach
    void requireStoredSession() {
        assumeTrue(sessionStore.load().isPresent(), "No stored session - run LibrusLoginLiveTest first");
    }

    @Test
    void current_schedule() {
        Schedule schedule = client.currentSchedule();

        assertFullyRecognized(schedule);
        assertThat(schedule.month()).isEqualTo(YearMonth.now());
    }

    @Test
    void next_month_schedule() {
        YearMonth nextMonth = YearMonth.now().plusMonths(1);

        Schedule schedule = client.schedule(nextMonth);

        assertFullyRecognized(schedule);
        assertThat(schedule.month()).isEqualTo(nextMonth);
    }

    // Logs only counts per entry kind - entries contain personal data
    private static void assertFullyRecognized(Schedule schedule) {
        log.info("Schedule {}: {}", schedule.month(), schedule.entries().stream()
                .collect(Collectors.groupingBy(entry -> entry.getClass().getSimpleName(), Collectors.counting())));
        assertThat(schedule.entriesOf(UnrecognizedEntry.class)).as("unrecognized entries").isEmpty();
    }

    @Test
    void attendance() {
        assertThat(client.attendance()).isNotNull();
    }

    // Logs only count and date range - announcements name pupils and staff
    @Test
    void announcements() {
        List<Announcement> announcements = client.announcements().announcements();

        assertThat(announcements).isNotEmpty().allSatisfy(announcement -> {
            assertThat(announcement.title()).isNotBlank();
            assertThat(announcement.content()).isNotBlank();
        });
        log.info("Announcements: {}, published {} .. {}", announcements.size(),
                announcements.getLast().publishedOn(), announcements.getFirst().publishedOn());
    }

    @Test
    void grades() {
        assertThat(client.grades()).isNotNull();
    }
}
