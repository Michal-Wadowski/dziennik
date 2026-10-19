package ddns.wadosm.sync;

import ddns.wadosm.librus.client.MessagesClient;
import ddns.wadosm.librus.client.SynergiaClient;
import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import io.micronaut.serde.ObjectMapper;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    private static final Clock IN_OCTOBER = Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final TimetableWeek THIS_WEEK = new TimetableWeek(LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 11));

    @Mock
    SynergiaClient synergia;

    @Mock
    MessagesClient messages;

    private final InMemoryDataStore store = new InMemoryDataStore();
    private SyncService service;

    @BeforeEach
    void setUp() {
        service = new SyncService(synergia, messages, new SyncItems(), new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()), IN_OCTOBER),
                new TimelineEvents(store), new TeacherSubjects(store), IN_OCTOBER);
    }

    @Test
    void fetches_this_and_next_month_and_week() {
        stubAllEmpty();

        service.syncAll();

        verify(synergia).schedule(OCTOBER);
        verify(synergia).schedule(OCTOBER.plusMonths(1));
        verify(synergia).timetable(THIS_WEEK);
        verify(synergia).timetable(THIS_WEEK.next());
        verify(messages).allInbox();
    }

    @Test
    void derives_events_after_fetched_kinds() {
        stubAllEmpty();

        assertThat(service.syncAll().results()).extracting(SyncResult::kind).endsWith(DataKind.EVENTS);
    }

    @Test
    void syncs_other_kinds_when_one_fails() {
        stubAllEmpty();
        when(synergia.grades()).thenThrow(new IllegalStateException("Librus down"));
        when(synergia.announcements()).thenReturn(new Announcements(List.of(
                new Announcement("Wycieczka", "Anna Nowak", LocalDate.of(2026, 10, 9), "Treść"))));

        SyncOutcome outcome = service.syncAll();

        assertThat(outcome.results()).extracting(SyncResult::kind).doesNotContain(DataKind.GRADES).contains(DataKind.ANNOUNCEMENTS);
        assertThat(outcome.failures()).extracting(SyncFailure::kind).containsExactly(DataKind.GRADES);
        assertThat(store.keys(DataKind.ANNOUNCEMENTS)).hasSize(1);
    }

    private void stubAllEmpty() {
        when(synergia.schedule(any())).thenAnswer(call -> new Schedule(call.getArgument(0), List.of()));
        when(synergia.timetable(any())).thenAnswer(call -> new Timetable(call.getArgument(0), List.of()));
        lenient().when(synergia.announcements()).thenReturn(new Announcements(List.of()));
        lenient().when(synergia.grades()).thenReturn(new Grades(List.of()));
        when(synergia.attendance()).thenReturn(new Attendance(List.of()));
        when(messages.allInbox()).thenReturn(List.of());
    }
}
