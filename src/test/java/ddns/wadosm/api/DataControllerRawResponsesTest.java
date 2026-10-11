package ddns.wadosm.api;

import ddns.wadosm.RawResponsesStore;
import ddns.wadosm.service.DataService;
import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.StoredItem;
import io.micronaut.json.tree.JsonNode;
import io.micronaut.serde.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Serves what a sync of the anonymised captures in raw-responses would store: every capture is parsed, turned into sync
 * items and synchronized into an in-memory store, then read through the controller as DTOs.
 */
@Slf4j
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DataControllerRawResponsesTest {

    private static final Instant COLLECTED_AT = Instant.parse("2026-10-10T10:00:00Z");
    private static final Clock DAY_LATER = Clock.fixed(COLLECTED_AT.plus(Duration.ofDays(1)), ZoneOffset.UTC);
    private static final int SCHEDULE_ENTRIES = 31;
    private static final int TIMETABLE_LESSONS = 54;
    private static final int ANNOUNCEMENTS = 5;
    private static final int GRADES_AND_SUBJECTS = 35 + 14;
    private static final int ATTENDANCE_ENTRIES = 4;
    private static final int INBOX_MESSAGES = 3;

    private final ObjectMapper objectMapper = ObjectMapper.getDefault();
    private DataService service;
    private DataController controller;

    @BeforeAll
    void collectRawResponses() {
        InMemoryDataStore store = new InMemoryDataStore();
        RawResponsesStore.collectInto(store);
        service = new DataService(store, DAY_LATER);
        controller = new DataController(service, new DataDtos(new ItemCodec(objectMapper)));
    }

    @Test
    void get_filtered() {
        assertThat(service.allKinds()).containsOnlyKeys(DataKind.values());
        assertThat(service.subjects()).contains("Informatyka", "Język polski", "Matematyka", "Wychowanie fizyczne");
        assertThat(service.teachers()).contains("Zielińska Anna", "Nowak-Wiśniewska Ewa");
        log.info("Subjects: {}", service.subjects());
        log.info("Teachers: {}", service.teachers());
    }

    @Test
    void get_filtered_by_teachers() {
        Set<String> teachers = service.teachers().stream()
                .filter(teacher -> teacher.startsWith("Kowalczyk"))
                .collect(Collectors.toSet());

        Map<DataKind, List<StoredItem>> filtered = service.allKinds(teachers);

        log.info("Items of {}: {}", teachers, filtered.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue().size())
                .collect(Collectors.joining(", ")));
        assertThat(teachers).containsExactly("Kowalczyk Maria");
        assertThat(filtered).allSatisfy((kind, items) -> assertThat(items).as(kind.name()).isNotEmpty());
        assertThat(filtered.get(DataKind.INBOX)).as("sender written as 'Maria Kowalczyk'").hasSize(1);
        assertThat(filtered.get(DataKind.ANNOUNCEMENTS)).as("author written as 'Maria Kowalczyk'").hasSize(1);
        assertThat(filtered.get(DataKind.ATTENDANCE)).hasSize(1);
        assertThat(filtered.get(DataKind.SCHEDULE)).extracting(StoredItem::type).containsOnly(ItemType.TEACHER_ABSENCE);
        assertThat(filtered.get(DataKind.GRADES)).extracting(StoredItem::type).containsOnly(ItemType.SUBJECT_GRADE);
    }

    @Test
    void logs_whole_response() throws IOException {
        Map<DataKind, List<ItemDto>> all = controller.all();

        log.info("GET /api/data:\n{}", objectMapper.writeValueAsString(all));

        assertThat(all).isNotEmpty();
    }

    @Test
    void serves_every_kind_with_all_collected_items() {
        assertThat(controller.all())
                .hasEntrySatisfying(DataKind.SCHEDULE, items -> assertThat(items).hasSize(SCHEDULE_ENTRIES))
                .hasEntrySatisfying(DataKind.TIMETABLE, items -> assertThat(items).hasSize(TIMETABLE_LESSONS))
                .hasEntrySatisfying(DataKind.ANNOUNCEMENTS, items -> assertThat(items).hasSize(ANNOUNCEMENTS))
                .hasEntrySatisfying(DataKind.GRADES, items -> assertThat(items).hasSize(GRADES_AND_SUBJECTS))
                .hasEntrySatisfying(DataKind.ATTENDANCE, items -> assertThat(items).hasSize(ATTENDANCE_ENTRIES))
                .hasEntrySatisfying(DataKind.INBOX, items -> assertThat(items).hasSize(INBOX_MESSAGES));
    }

    @Test
    void serves_item_with_key_scope_type_data_and_timestamps() {
        ItemDto event = item(DataKind.SCHEDULE, "event:10684183");

        assertThat(event.scope()).isEqualTo("2026-10");
        assertThat(event.type()).isEqualTo(ItemType.LESSON_EVENT);
        assertThat(event.firstSeenAt()).isEqualTo(COLLECTED_AT);
        assertThat(event.updatedAt()).isEqualTo(COLLECTED_AT);
        assertThat(text(event.data(), "date")).isEqualTo("2026-10-02");
        assertThat(text(event.data(), "subject")).isEqualTo("Język polski");
        assertThat(text(event.data(), "category")).isEqualTo("OTHER_INFORMATION");
        assertThat(text(event.data(), "teacher")).isEqualTo("Szymańska Ewelina");
        assertThat(text(event.data(), "addedAt")).isEqualTo("2026-09-25T11:38:02");
    }

    @Test
    void serves_schedule_entries_of_every_kind() {
        assertThat(controller.ofKind(DataKind.SCHEDULE))
                .extracting(ItemDto::type)
                .contains(ItemType.LESSON_EVENT, ItemType.TEACHER_ABSENCE, ItemType.PARENT_MEETING, ItemType.CANCELLED_LESSON,
                        ItemType.SUBSTITUTION, ItemType.SCHOOL_NOTICE)
                .doesNotContain(ItemType.UNRECOGNIZED_ENTRY);
    }

    @Test
    void serves_timetable_lesson_of_its_week() {
        ItemDto lesson = item(DataKind.TIMETABLE, "lesson:2026-10-05:1:Informatyka");

        assertThat(lesson.scope()).isEqualTo("2026-10-05_2026-10-11");
        assertThat(text(lesson.data(), "from")).isEqualTo("08:00:00");
        assertThat(text(lesson.data(), "teacher")).isEqualTo("Zielińska Anna");
        assertThat(text(lesson.data(), "room")).isEqualTo("53");
    }

    @Test
    void serves_grade_with_its_subject_and_subject_summary() {
        JsonNode grade = item(DataKind.GRADES, "grade:3224658").data();

        assertThat(text(grade, "subject")).isEqualTo("Matematyka");
        assertThat(text(grade.get("grade"), "value")).isEqualTo("5");
        assertThat(text(grade.get("grade"), "corrects")).isEqualTo("1 (Kartkówka)");
        assertThat(item(DataKind.GRADES, "subject:Matematyka").type()).isEqualTo(ItemType.SUBJECT_SUMMARY);
    }

    @Test
    void serves_announcement_attendance_and_message() {
        assertThat(controller.ofKind(DataKind.ANNOUNCEMENTS)).extracting(item -> text(item.data(), "author")).contains("Jan Kowalski");
        assertThat(text(item(DataKind.ATTENDANCE, "attendance:2026-10-06:5").data(), "type")).isEqualTo("LATE");
        JsonNode unread = item(DataKind.INBOX, "message:1000003").data();
        assertThat(text(unread, "topic")).isEqualTo("Wycieczka do muzeum");
        assertThat(unread.get("readAt")).isNull();
    }

    @Test
    void serves_collected_items_as_added_changes_within_period() {
        int collected = SCHEDULE_ENTRIES + TIMETABLE_LESSONS + ANNOUNCEMENTS + GRADES_AND_SUBJECTS + ATTENDANCE_ENTRIES + INBOX_MESSAGES;

        assertThat(controller.changes(Duration.ofDays(2))).hasSize(collected)
                .allSatisfy(change -> assertThat(change.change()).isEqualTo(ChangeType.ADDED));
        assertThat(controller.changes(Duration.ofHours(12))).isEmpty();
    }

    private ItemDto item(DataKind kind, String key) {
        return controller.ofKind(kind).stream()
                .filter(item -> key.equals(item.key()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No " + kind + " item " + key));
    }

    private static String text(JsonNode node, String field) {
        return node.get(field).getStringValue();
    }
}
