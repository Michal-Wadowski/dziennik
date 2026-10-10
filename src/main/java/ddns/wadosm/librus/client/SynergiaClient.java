package ddns.wadosm.librus.client;

import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.parser.announcement.AnnouncementsParser;
import ddns.wadosm.librus.parser.attendance.AttendanceParser;
import ddns.wadosm.librus.parser.CsrfTokenParser;
import ddns.wadosm.librus.parser.grade.GradesParser;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.librus.parser.schedule.ScheduleParser;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.YearMonth;

import static ddns.wadosm.librus.client.SynergiaPage.ANNOUNCEMENTS;
import static ddns.wadosm.librus.client.SynergiaPage.ATTENDANCE;
import static ddns.wadosm.librus.client.SynergiaPage.GRADES;
import static ddns.wadosm.librus.client.SynergiaPage.SCHEDULE;

/**
 * Typed access to synergia pages: fetches a page through {@link LibrusConnector} and parses it into a model.
 */
@Singleton
@RequiredArgsConstructor
public class SynergiaClient {

    private final LibrusConnector connector;
    private final CsrfTokenParser csrfTokenParser;
    private final ScheduleParser scheduleParser;
    private final AttendanceParser attendanceParser;
    private final AnnouncementsParser announcementsParser;
    private final GradesParser gradesParser;
    private final Clock clock;

    public Schedule currentSchedule() {
        return schedule(YearMonth.now(clock));
    }

    /**
     * Synergia remembers the month last selected in the session, so the page may show any month. Another month is
     * selected by submitting the page form, which requires the CSRF token embedded in that page.
     */
    public Schedule schedule(YearMonth month) {
        String page = fetch(SCHEDULE);
        Schedule shown = scheduleParser.parse(page);
        if (shown.month().equals(month)) {
            return shown;
        }
        ScheduleForm form = new ScheduleForm(csrfTokenParser.parse(page), month);
        Schedule selected = scheduleParser.parse(connector.submitForm(SCHEDULE.path(), form.fields()));
        if (!selected.month().equals(month)) {
            throw new LibrusContentException("Requested schedule of " + month + ", got " + selected.month());
        }
        return selected;
    }

    public Attendance attendance() {
        return attendanceParser.parse(fetch(ATTENDANCE));
    }

    public Announcements announcements() {
        return announcementsParser.parse(fetch(ANNOUNCEMENTS));
    }

    public Grades grades() {
        return gradesParser.parse(fetch(GRADES));
    }

    private String fetch(SynergiaPage page) {
        return connector.fetchHtml(page.path());
    }
}
