package ddns.wadosm.librus.client;

import ddns.wadosm.librus.session.SessionStore;
import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.TreeMap;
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

    @Test
    void current_timetable() {
        Timetable timetable = client.currentTimetable();

        assertThat(timetable.week()).isEqualTo(TimetableWeek.containing(LocalDate.now()));
        logLessonCounts(timetable);
    }

    @Test
    void next_week_timetable() {
        TimetableWeek nextWeek = TimetableWeek.containing(LocalDate.now()).next();

        Timetable timetable = client.timetable(nextWeek);

        assertThat(timetable.week()).isEqualTo(nextWeek);
        assertThat(timetable.lessons()).allSatisfy(lesson -> assertThat(nextWeek.contains(lesson.date())).isTrue());
        logLessonCounts(timetable);
    }

    // Logs only lesson counts per day - the timetable names teachers
    private static void logLessonCounts(Timetable timetable) {
        log.info("Timetable {}: {}", timetable.week(), timetable.lessons().stream()
                .collect(Collectors.groupingBy(TimetableLesson::date, TreeMap::new, Collectors.counting())));
    }

    // Logs only counts per entry kind - entries contain personal data
    private static void assertFullyRecognized(Schedule schedule) {
        log.info("Schedule {}: {}", schedule.month(), schedule.entries().stream()
                .collect(Collectors.groupingBy(entry -> entry.getClass().getSimpleName(), Collectors.counting())));
        assertThat(schedule.entriesOf(UnrecognizedEntry.class)).as("unrecognized entries").isEmpty();
    }

    // Logs only counts - entries are personal data
    @Test
    void attendance() {
        List<AttendanceEntry> entries = client.attendance().entries();

        assertThat(entries).allSatisfy(entry -> assertThat(entry.type()).isNotEqualTo(AttendanceType.UNKNOWN));
        log.info("Attendance: {}", entries.stream()
                .collect(Collectors.groupingBy(AttendanceEntry::type, Collectors.counting())));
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

    // Logs only counts - grades are personal data
    @Test
    void grades() {
        List<SubjectGrades> subjects = client.grades().subjects();

        assertThat(subjects).isNotEmpty();
        log.info("Grades: {} subjects, {} grades", subjects.size(), subjects.stream().mapToInt(subject -> subject.grades().size()).sum());
    }
}
