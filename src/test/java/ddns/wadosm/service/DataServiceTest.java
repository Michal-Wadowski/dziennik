package ddns.wadosm.service;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectSummary;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.StoredChange;
import ddns.wadosm.store.StoredItem;
import ddns.wadosm.store.SyncItem;
import ddns.wadosm.sync.Synchronizer;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DataServiceTest {

    private static final Instant SYNCED_AT = Instant.parse("2026-10-10T10:00:00Z");
    private static final LocalDate MONDAY = LocalDate.of(2026, 10, 5);
    private static final String WEEK = "2026-10-05_2026-10-11";

    private final InMemoryDataStore store = new InMemoryDataStore();
    private final DataService service = new DataService(store, Clock.fixed(SYNCED_AT.plus(Duration.ofDays(1)), ZoneOffset.UTC));

    @BeforeEach
    void collect() {
        Synchronizer synchronizer = new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()), Clock.fixed(SYNCED_AT, ZoneOffset.UTC));
        synchronizer.sync(DataKind.TIMETABLE, Set.of(WEEK), List.of(
                lesson(1, "Matematyka", "Nowak-Wiśniewska Ewa"),
                lesson(2, "Informatyka", "Zielińska Anna"),
                lesson(3, "Matematyka", "Nowak-Wiśniewska Ewa")));
        synchronizer.sync(DataKind.ANNOUNCEMENTS, Set.of("all"), List.of(new SyncItem("announcement:1", "all",
                new Announcement("Wycieczka", "Jan Kowalski", MONDAY, "Treść"))));
    }

    @Test
    void returns_every_kind_also_without_items() {
        assertThat(service.allKinds())
                .containsOnlyKeys(DataKind.values())
                .hasEntrySatisfying(DataKind.TIMETABLE, items -> assertThat(items).hasSize(3))
                .hasEntrySatisfying(DataKind.GRADES, items -> assertThat(items).isEmpty());
    }

    @Test
    void lists_subjects_of_timetable_once_and_sorted() {
        assertThat(service.subjects()).containsExactly("Informatyka", "Matematyka");
    }

    @Test
    void lists_teachers_of_timetable_once_and_sorted() {
        assertThat(service.teachers()).containsExactly("Nowak-Wiśniewska Ewa", "Zielińska Anna");
    }

    @Test
    void keeps_only_items_of_given_teachers() {
        Map<DataKind, List<StoredItem>> filtered = service.allKinds(Set.of("Zielińska Anna"));

        assertThat(filtered).containsOnlyKeys(DataKind.values());
        assertThat(filtered.get(DataKind.TIMETABLE)).extracting(item -> item.data(TimetableLesson.class).orElseThrow().subject())
                .containsExactly("Informatyka");
        assertThat(filtered.get(DataKind.ANNOUNCEMENTS)).isEmpty();
    }

    @Test
    void matches_teacher_regardless_of_name_order_and_case() {
        sync(DataKind.SCHEDULE, "2026-10",
                new SyncItem("cancelled:1", "2026-10", new CancelledLesson(MONDAY, "Anna Zielińska", 6, "Informatyka")));

        assertThat(service.allKinds(Set.of("zielińska anna")).get(DataKind.SCHEDULE)).hasSize(1);
    }

    @Test
    void matches_announcement_author_and_grade_teacher() {
        sync(DataKind.GRADES, "all",
                new SyncItem("grade:1", "all", new SubjectGrade("Informatyka", grade("Zielińska Anna"))),
                new SyncItem("subject:Informatyka", "all", new SubjectSummary("Informatyka", Optional.empty(), Optional.empty(),
                        Optional.empty())));

        Map<DataKind, List<StoredItem>> filtered = service.allKinds(Set.of("Kowalski Jan", "Zielińska Anna"));

        assertThat(filtered.get(DataKind.ANNOUNCEMENTS)).hasSize(1);
        assertThat(filtered.get(DataKind.GRADES)).extracting(StoredItem::type).containsExactly(ItemType.SUBJECT_GRADE);
    }

    @Test
    void leaves_out_items_without_teacher() {
        sync(DataKind.SCHEDULE, "2026-10", new SyncItem("notice:1", "2026-10", new SchoolNotice(1, MONDAY, "Dzień wolny")));

        assertThat(service.allKinds(Set.of("Zielińska Anna")).get(DataKind.SCHEDULE)).isEmpty();
    }

    @Test
    void returns_nothing_for_no_teachers() {
        assertThat(service.allKinds(Set.of())).allSatisfy((kind, items) -> assertThat(items).isEmpty());
    }

    @Test
    void returns_changes_within_period() {
        assertThat(service.changes(Duration.ofDays(2))).hasSize(4).extracting(StoredChange::kind).contains(DataKind.ANNOUNCEMENTS);
        assertThat(service.changes(Duration.ofHours(12))).isEmpty();
    }

    private void sync(DataKind kind, String scope, SyncItem... items) {
        new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()), Clock.fixed(SYNCED_AT, ZoneOffset.UTC))
                .sync(kind, Set.of(scope), List.of(items));
    }

    private static Grade grade(String teacher) {
        return new Grade(1, 1, "5", Optional.empty(), "Kartkówka", MONDAY, teacher, teacher, Optional.empty(), Optional.empty(), false);
    }

    private static SyncItem lesson(int number, String subject, String teacher) {
        return new SyncItem("lesson:" + MONDAY + ":" + number + ":" + subject, WEEK,
                new TimetableLesson(MONDAY, number, LocalTime.of(7 + number, 0), LocalTime.of(7 + number, 45), subject, teacher,
                        Optional.empty()));
    }
}
