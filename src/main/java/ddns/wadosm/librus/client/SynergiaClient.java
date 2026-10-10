package ddns.wadosm.librus.client;

import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.parser.announcement.AnnouncementsParser;
import ddns.wadosm.librus.parser.attendance.AttendanceParser;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.librus.parser.CsrfTokenParser;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.grade.GradesParser;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.librus.parser.schedule.ScheduleParser;
import ddns.wadosm.librus.parser.timetable.TimetableParser;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.SequencedMap;
import java.util.function.Function;

import static ddns.wadosm.librus.client.SynergiaPage.ANNOUNCEMENTS;
import static ddns.wadosm.librus.client.SynergiaPage.ATTENDANCE;
import static ddns.wadosm.librus.client.SynergiaPage.GRADES;
import static ddns.wadosm.librus.client.SynergiaPage.SCHEDULE;
import static ddns.wadosm.librus.client.SynergiaPage.TIMETABLE;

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
    private final TimetableParser timetableParser;
    private final Clock clock;

    public Schedule currentSchedule() {
        return schedule(YearMonth.now(clock));
    }

    public Schedule schedule(YearMonth month) {
        return showing(SCHEDULE, scheduleParser, Schedule::month, month, token -> new ScheduleForm(token, month).fields());
    }

    public Timetable currentTimetable() {
        return timetable(TimetableWeek.containing(LocalDate.now(clock)));
    }

    public Timetable timetable(TimetableWeek week) {
        return showing(TIMETABLE, timetableParser, Timetable::week, week, token -> new TimetableForm(token, week).fields());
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

    /**
     * Synergia remembers the month or week last selected in the session, so a page may show any of them. Another one is
     * selected by submitting the page form, which requires the CSRF token embedded in that page.
     */
    private <T, S> T showing(SynergiaPage page, HtmlParser<T> parser, Function<T, S> shown, S requested,
                             Function<String, SequencedMap<String, String>> formWithToken) {
        String html = fetch(page);
        T current = parser.parse(html);
        if (shown.apply(current).equals(requested)) {
            return current;
        }
        T selected = parser.parse(connector.submitForm(page.path(), formWithToken.apply(csrfTokenParser.parse(html))));
        if (!shown.apply(selected).equals(requested)) {
            throw new LibrusContentException("Requested " + page + " of " + requested + ", got " + shown.apply(selected));
        }
        return selected;
    }

    private String fetch(SynergiaPage page) {
        return connector.fetchHtml(page.path());
    }
}
