package ddns.wadosm;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.parser.announcement.AnnouncementsParser;
import ddns.wadosm.librus.parser.attendance.AttendanceParser;
import ddns.wadosm.librus.parser.grade.GradesParser;
import ddns.wadosm.librus.parser.message.InboxParser;
import ddns.wadosm.librus.parser.schedule.ScheduleParser;
import ddns.wadosm.librus.parser.timetable.TimetableParser;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.SyncItem;
import ddns.wadosm.sync.SyncItems;
import ddns.wadosm.sync.Synchronizer;
import ddns.wadosm.sync.TimelineEvents;
import io.micronaut.serde.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static ddns.wadosm.store.DataKind.WHOLE_SET;

/**
 * Fills a store the way a sync would, from the anonymised captures in raw-responses (no Librus, no personal data).
 */
public final class RawResponsesStore {

    private static final Clock COLLECTED_AT = Clock.fixed(Instant.parse("2026-10-10T10:00:00Z"), ZoneOffset.UTC);
    private static final List<String> SCHEDULE_MONTHS = List.of("2026-09", "2026-10");
    private static final List<String> TIMETABLE_WEEKS = List.of("2026-10-05", "2026-10-12");
    private static final int FIRST_PAGE = 1;

    private RawResponsesStore() {
    }

    public static void collectInto(DataStore store) {
        ObjectMapper objectMapper = ObjectMapper.getDefault();
        SyncItems items = new SyncItems();
        Synchronizer synchronizer = new Synchronizer(store, new ItemCodec(objectMapper), COLLECTED_AT);

        ScheduleParser scheduleParser = new ScheduleParser();
        synchronizer.sync(DataKind.SCHEDULE, Set.copyOf(SCHEDULE_MONTHS), SCHEDULE_MONTHS.stream()
                .flatMap(month -> scheduleParser.parse(RawResponses.read("terminarz/" + month + ".html")).entries().stream()
                        .map(entry -> items.scheduleEntry(entry, month)))
                .toList());

        TimetableParser timetableParser = new TimetableParser();
        List<SyncItem> lessons = TIMETABLE_WEEKS.stream()
                .map(monday -> timetableParser.parse(RawResponses.read("przegladaj_plan_lekcji/" + monday + ".html")))
                .flatMap(timetable -> timetable.lessons().stream()
                        .map(lesson -> items.timetableLesson(lesson, timetable.week().formValue())))
                .toList();
        synchronizer.sync(DataKind.TIMETABLE, Set.copyOf(lessons.stream().map(SyncItem::scope).toList()), lessons);

        wholeSet(synchronizer, DataKind.ANNOUNCEMENTS, new AnnouncementsParser().parse(RawResponses.read("ogloszenia/2026-10.html"))
                .announcements().stream().map(items::announcement));
        wholeSet(synchronizer, DataKind.GRADES, new GradesParser().parse(RawResponses.read("przegladaj_oceny/2026-10.html"))
                .subjects().stream().flatMap(items::subjectGrades));
        wholeSet(synchronizer, DataKind.ATTENDANCE, new AttendanceParser().parse(RawResponses.read("przegladaj_nb/2026-10.html"))
                .entries().stream().map(items::attendance));
        wholeSet(synchronizer, DataKind.INBOX, new InboxParser(objectMapper).parse(RawResponses.read("wiadomosci/inbox-page-1.json"), FIRST_PAGE)
                .messages().stream().map(items::message));

        TimelineEvents.Derived events = new TimelineEvents(store).derive();
        synchronizer.sync(DataKind.EVENTS, events.scopes(), events.items());
    }

    private static void wholeSet(Synchronizer synchronizer, DataKind kind, Stream<SyncItem> fetched) {
        synchronizer.sync(kind, Set.of(WHOLE_SET), fetched.toList());
    }
}
