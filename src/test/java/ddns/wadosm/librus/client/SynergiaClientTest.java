package ddns.wadosm.librus.client;

import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.librus.parser.announcement.AnnouncementsParser;
import ddns.wadosm.librus.parser.attendance.AttendanceParser;
import ddns.wadosm.librus.parser.CsrfTokenParser;
import ddns.wadosm.librus.parser.grade.GradesParser;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.librus.parser.schedule.ScheduleParser;
import ddns.wadosm.librus.parser.timetable.TimetableParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.SequencedMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SynergiaClientTest {

    private static final Clock IN_OCTOBER = Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    private static final String OCTOBER_PAGE = "<script>var csrfTokenValue = \"tok/en=\";</script><html>październik</html>";
    private static final String NOVEMBER_PAGE = "<html>listopad</html>";
    private static final SequencedMap<String, String> NOVEMBER_FORM = new ScheduleForm("tok/en=", NOVEMBER).fields();
    private static final Schedule OCTOBER_SCHEDULE = new Schedule(OCTOBER, List.of());
    private static final Schedule NOVEMBER_SCHEDULE = new Schedule(NOVEMBER, List.of());
    private static final TimetableWeek THIS_WEEK = new TimetableWeek(LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 11));
    private static final TimetableWeek NEXT_WEEK = THIS_WEEK.next();
    private static final Timetable THIS_WEEK_TIMETABLE = new Timetable(THIS_WEEK, List.of());

    @Mock
    LibrusConnector connector;

    @Mock
    ScheduleParser scheduleParser;

    @Mock
    AttendanceParser attendanceParser;

    @Mock
    AnnouncementsParser announcementsParser;

    @Mock
    GradesParser gradesParser;

    @Mock
    TimetableParser timetableParser;

    private SynergiaClient client;

    @BeforeEach
    void setUp() {
        client = new SynergiaClient(connector, new CsrfTokenParser(), scheduleParser, attendanceParser, announcementsParser,
                gradesParser, timetableParser, IN_OCTOBER);
    }

    @Test
    void uses_shown_page_when_it_has_requested_month() {
        when(connector.fetchHtml("/terminarz")).thenReturn(OCTOBER_PAGE);
        when(scheduleParser.parse(OCTOBER_PAGE)).thenReturn(OCTOBER_SCHEDULE);

        assertThat(client.currentSchedule()).isSameAs(OCTOBER_SCHEDULE);
        verify(connector, never()).submitForm(any(), any());
    }

    @Test
    void selects_other_month_with_csrf_token_from_shown_page() {
        when(connector.fetchHtml("/terminarz")).thenReturn(OCTOBER_PAGE);
        when(scheduleParser.parse(OCTOBER_PAGE)).thenReturn(OCTOBER_SCHEDULE);
        when(connector.submitForm("/terminarz", NOVEMBER_FORM)).thenReturn(NOVEMBER_PAGE);
        when(scheduleParser.parse(NOVEMBER_PAGE)).thenReturn(NOVEMBER_SCHEDULE);

        assertThat(client.schedule(NOVEMBER)).isSameAs(NOVEMBER_SCHEDULE);
    }

    @Test
    void selects_current_month_when_session_remembers_another_one() {
        String novemberPageWithToken = "<script>var csrfTokenValue = \"tok/en=\";</script>" + NOVEMBER_PAGE;
        SequencedMap<String, String> octoberForm = new ScheduleForm("tok/en=", OCTOBER).fields();
        when(connector.fetchHtml("/terminarz")).thenReturn(novemberPageWithToken);
        when(scheduleParser.parse(novemberPageWithToken)).thenReturn(NOVEMBER_SCHEDULE);
        when(connector.submitForm("/terminarz", octoberForm)).thenReturn(OCTOBER_PAGE);
        when(scheduleParser.parse(OCTOBER_PAGE)).thenReturn(OCTOBER_SCHEDULE);

        assertThat(client.currentSchedule()).isSameAs(OCTOBER_SCHEDULE);
    }

    @Test
    void fails_when_page_shows_other_month_than_requested() {
        when(connector.fetchHtml("/terminarz")).thenReturn(OCTOBER_PAGE);
        when(scheduleParser.parse(OCTOBER_PAGE)).thenReturn(OCTOBER_SCHEDULE);
        when(connector.submitForm("/terminarz", NOVEMBER_FORM)).thenReturn(NOVEMBER_PAGE);
        when(scheduleParser.parse(NOVEMBER_PAGE)).thenReturn(OCTOBER_SCHEDULE);

        assertThatThrownBy(() -> client.schedule(NOVEMBER))
                .isInstanceOf(LibrusContentException.class)
                .hasMessageContaining("2026-11");
    }

    @Test
    void uses_shown_timetable_when_it_has_current_week() {
        when(connector.fetchHtml("/przegladaj_plan_lekcji")).thenReturn(OCTOBER_PAGE);
        when(timetableParser.parse(OCTOBER_PAGE)).thenReturn(THIS_WEEK_TIMETABLE);

        assertThat(client.currentTimetable()).isSameAs(THIS_WEEK_TIMETABLE);
        verify(connector, never()).submitForm(any(), any());
    }

    @Test
    void selects_other_week_with_csrf_token_from_shown_page() {
        Timetable nextWeekTimetable = new Timetable(NEXT_WEEK, List.of());
        when(connector.fetchHtml("/przegladaj_plan_lekcji")).thenReturn(OCTOBER_PAGE);
        when(timetableParser.parse(OCTOBER_PAGE)).thenReturn(THIS_WEEK_TIMETABLE);
        when(connector.submitForm("/przegladaj_plan_lekcji", new TimetableForm("tok/en=", NEXT_WEEK).fields())).thenReturn(NOVEMBER_PAGE);
        when(timetableParser.parse(NOVEMBER_PAGE)).thenReturn(nextWeekTimetable);

        assertThat(client.timetable(NEXT_WEEK)).isSameAs(nextWeekTimetable);
    }

    @Test
    void fails_when_page_shows_other_week_than_requested() {
        when(connector.fetchHtml("/przegladaj_plan_lekcji")).thenReturn(OCTOBER_PAGE);
        when(timetableParser.parse(OCTOBER_PAGE)).thenReturn(THIS_WEEK_TIMETABLE);
        when(connector.submitForm("/przegladaj_plan_lekcji", new TimetableForm("tok/en=", NEXT_WEEK).fields())).thenReturn(NOVEMBER_PAGE);
        when(timetableParser.parse(NOVEMBER_PAGE)).thenReturn(THIS_WEEK_TIMETABLE);

        assertThatThrownBy(() -> client.timetable(NEXT_WEEK))
                .isInstanceOf(LibrusContentException.class)
                .hasMessageContaining("2026-10-12");
    }

    @Test
    void fetches_attendance() {
        Attendance attendance = new Attendance(List.of());
        when(connector.fetchHtml("/przegladaj_nb/uczen")).thenReturn("<html>nb</html>");
        when(attendanceParser.parse("<html>nb</html>")).thenReturn(attendance);

        assertThat(client.attendance()).isSameAs(attendance);
    }

    @Test
    void fetches_announcements() {
        Announcements announcements = new Announcements(List.of());
        when(connector.fetchHtml("/ogloszenia")).thenReturn("<html>ogloszenia</html>");
        when(announcementsParser.parse("<html>ogloszenia</html>")).thenReturn(announcements);

        assertThat(client.announcements()).isSameAs(announcements);
    }

    @Test
    void fetches_grades() {
        Grades grades = new Grades(List.of());
        when(connector.fetchHtml("/przegladaj_oceny/uczen")).thenReturn("<html>oceny</html>");
        when(gradesParser.parse("<html>oceny</html>")).thenReturn(grades);

        assertThat(client.grades()).isSameAs(grades);
    }
}
