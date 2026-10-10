package ddns.wadosm.librus.parser;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.parser.announcement.AnnouncementsParser;
import ddns.wadosm.librus.parser.attendance.AttendanceParser;
import ddns.wadosm.librus.parser.grade.GradesParser;
import ddns.wadosm.librus.parser.message.InboxParser;
import ddns.wadosm.librus.parser.message.MessageParser;
import ddns.wadosm.librus.parser.schedule.ScheduleParser;
import ddns.wadosm.librus.parser.timetable.TimetableParser;
import io.micronaut.serde.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Parses the original (not anonymised) captures from raw-responses/original and logs every entry. The originals are
 * gitignored personal data, so the tests skip when a capture is missing and are excluded from the build ("original" tag).
 */
@Slf4j
@Tag("original")
class OriginalCapturesTest {

    private static final String ORIGINALS = "original/";
    private static final int FIRST_PAGE = 1;

    @Test
    void logs_all_schedule_entries_of_september() {
        logSchedule(original("terminarz/terminarz-2026.09.html"));
    }

    @Test
    void logs_all_schedule_entries_of_october() {
        logSchedule(original("terminarz/terminarz-2026.10.html"));
    }

    @Test
    void logs_all_announcements() {
        List<Announcement> announcements = new AnnouncementsParser().parse(original("ogloszenia/example.html")).announcements();

        log.info("{} announcements:\n{}", announcements.size(), lines(announcements));
        assertThat(announcements).isNotEmpty();
    }

    @Test
    void logs_all_grades() {
        List<SubjectGrades> subjects = new GradesParser().parse(original("przegladaj_oceny/example.html")).subjects();

        log.info("{} subjects:\n{}", subjects.size(), subjects.stream()
                .map(subject -> subject.subject() + ":\n" + subject.grades().stream()
                        .map(grade -> "    " + grade)
                        .collect(Collectors.joining("\n")))
                .collect(Collectors.joining("\n")));
        assertThat(subjects).isNotEmpty();
    }

    @Test
    void logs_all_attendance_entries() {
        List<AttendanceEntry> entries = new AttendanceParser().parse(original("przegladaj_nb/example.html")).entries();

        log.info("{} attendance entries:\n{}", entries.size(), lines(entries));
        assertThat(entries).extracting(AttendanceEntry::type).doesNotContain(AttendanceType.UNKNOWN);
    }

    @Test
    void logs_all_lessons_of_first_week() {
        logTimetable(original("przegladaj_plan_lekcji/2026-10-05.html"));
    }

    @Test
    void logs_all_lessons_of_second_week() {
        logTimetable(original("przegladaj_plan_lekcji/2026-10-12.html"));
    }

    @Test
    void logs_all_inbox_messages() {
        List<MessageSummary> messages = new InboxParser(ObjectMapper.getDefault())
                .parse(original("wiadomosci/inbox-page-1.json"), FIRST_PAGE).messages();

        log.info("{} inbox messages:\n{}", messages.size(), lines(messages));
        assertThat(messages).isNotEmpty();
    }

    @Test
    void logs_message() {
        Message message = new MessageParser(ObjectMapper.getDefault()).parse(original("wiadomosci/message.json"));

        log.info("Message:\n{}", message);
        assertThat(message.content()).isNotEmpty();
    }

    private static void logTimetable(String html) {
        Timetable timetable = new TimetableParser().parse(html);

        log.info("Timetable {} - {} lessons:\n{}", timetable.week(), timetable.lessons().size(), lines(timetable.lessons()));
        assertThat(timetable.lessons()).isNotEmpty();
    }

    private static void logSchedule(String html) {
        Schedule schedule = new ScheduleParser().parse(html);
        List<ScheduleEntry> entries = schedule.entries();

        log.info("Schedule {} - {} entries:\n{}", schedule.month(), entries.size(), lines(entries));
        assertThat(schedule.entriesOf(UnrecognizedEntry.class)).as("unrecognized entries").isEmpty();
    }

    private static String original(String path) {
        return RawResponses.find(ORIGINALS + path)
                .orElseGet(() -> {
                    assumeTrue(false, "No original capture " + path + " - it is gitignored and exists only locally");
                    return "";
                });
    }

    private static String lines(List<?> entries) {
        return entries.stream()
                .map(Object::toString)
                .collect(Collectors.joining("\n"));
    }
}
