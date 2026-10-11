package ddns.wadosm.api;

import ddns.wadosm.RawResponsesStore;
import ddns.wadosm.service.DataService;
import ddns.wadosm.store.ChangeType;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.StoredItem;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.exceptions.HttpStatusException;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    private static final int SEPTEMBER_ENTRIES = 23;
    private static final int TIMETABLE_LESSONS = 54;
    private static final int ANNOUNCEMENTS = 5;
    private static final int GRADES_AND_SUBJECTS = 35 + 14;
    private static final int ATTENDANCE_ENTRIES = 4;
    private static final int INBOX_MESSAGES = 3;
    private static final int EVENTS = 35 + ATTENDANCE_ENTRIES;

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

        Map<DataKind, List<StoredItem>> filtered = service.allKindsOfTeachers(teachers, Set.of());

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
    void serves_items_of_teaching_staff_only() {
        Map<DataKind, List<ItemDto>> all = controller.all(null);
        Map<DataKind, List<ItemDto>> teaching = controller.teaching(false, null);

        log.info("Teaching staff items: {}", teaching.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue().size() + "/" + all.get(entry.getKey()).size())
                .collect(Collectors.joining(", ")));
        assertThat(teaching).containsOnlyKeys(DataKind.values());
        assertThat(teaching.get(DataKind.TIMETABLE)).hasSameSizeAs(all.get(DataKind.TIMETABLE));
        assertThat(teaching.get(DataKind.ANNOUNCEMENTS)).as("only the one by Maria Kowalczyk")
                .extracting(item -> text(item.data(), "author")).containsExactly("Maria Kowalczyk");
        assertThat(teaching.get(DataKind.INBOX)).extracting(item -> text(item.data(), "sender")).containsExactly("Maria Kowalczyk");
        assertThat(teaching.get(DataKind.SCHEDULE)).extracting(ItemDto::type).doesNotContain(ItemType.SCHOOL_NOTICE);
        assertThat(teaching.get(DataKind.GRADES)).extracting(ItemDto::type).containsOnly(ItemType.SUBJECT_GRADE);
    }

    @Test
    void serves_all_communication_with_teaching_staff_items() {
        Map<DataKind, List<ItemDto>> all = controller.all(null);
        Map<DataKind, List<ItemDto>> teaching = controller.teaching(true, null);

        assertThat(teaching.get(DataKind.ANNOUNCEMENTS)).hasSameSizeAs(all.get(DataKind.ANNOUNCEMENTS));
        assertThat(teaching.get(DataKind.INBOX)).hasSameSizeAs(all.get(DataKind.INBOX));
        assertThat(teaching.get(DataKind.SCHEDULE)).as("other kinds stay filtered").hasSizeLessThan(all.get(DataKind.SCHEDULE).size());
        assertThat(teaching.get(DataKind.GRADES)).extracting(ItemDto::type).containsOnly(ItemType.SUBJECT_GRADE);
    }

    @Test
    void selects_schedule_month_and_keeps_other_kinds_complete() {
        Map<DataKind, List<ItemDto>> september = controller.all(Set.of("2026-09"));

        assertThat(september.get(DataKind.SCHEDULE)).hasSize(SEPTEMBER_ENTRIES)
                .allSatisfy(item -> assertThat(item.scope()).isEqualTo("2026-09"));
        assertThat(september.get(DataKind.TIMETABLE)).hasSize(TIMETABLE_LESSONS);
        assertThat(september.get(DataKind.GRADES)).hasSize(GRADES_AND_SUBJECTS);
    }

    @Test
    void selects_timetable_week_of_one_kind() {
        assertThat(controller.ofKind(DataKind.TIMETABLE, Set.of("2026-10-12_2026-10-18"))).hasSize(TIMETABLE_LESSONS / 2)
                .allSatisfy(item -> assertThat(item.scope()).isEqualTo("2026-10-12_2026-10-18"));
    }

    @Test
    void selects_scope_of_teaching_staff_items() {
        assertThat(controller.teaching(false, Set.of("2026-10")).get(DataKind.SCHEDULE))
                .isNotEmpty()
                .allSatisfy(item -> assertThat(item.scope()).isEqualTo("2026-10"));
    }

    @Test
    void rejects_unknown_scope_format() {
        assertThatThrownBy(() -> controller.all(Set.of("2026-9")))
                .isInstanceOfSatisfying(HttpStatusException.class, e -> assertThat(e.getStatus().getCode()).isEqualTo(HttpStatus.BAD_REQUEST.getCode()));
    }

    @Test
    void serves_timeline_of_grades_and_attendance_newest_first() {
        List<ItemDto> timeline = controller.timeline(null);

        log.info("Timeline:\n{}", timeline.stream()
                .map(item -> text(item.data(), "date") + " " + Optional.ofNullable(item.data().get("time")).map(JsonNode::getStringValue).orElse("--:--")
                        + " " + text(item.data(), "type") + " "
                        + text(item.data(), "subject") + ": " + text(item.data(), "title"))
                .collect(Collectors.joining("\n")));
        assertThat(timeline).hasSize(EVENTS).allSatisfy(item -> assertThat(item.type()).isEqualTo(ItemType.TIMELINE_EVENT));
        assertThat(timeline).extracting(item -> text(item.data(), "date")).isSortedAccordingTo(Comparator.reverseOrder());
        assertThat(timeline.getFirst().data().get("sourceKey").getStringValue()).isEqualTo("grade:3224658");
    }

    @Test
    void times_attendance_events_by_lesson_hours() {
        assertThat(text(item(DataKind.EVENTS, "event:attendance:2026-10-06:5").data(), "time")).isEqualTo("11:45:00");
    }

    @Test
    void selects_timeline_of_month() {
        assertThat(controller.timeline(Set.of("2026-09"))).isNotEmpty()
                .allSatisfy(item -> assertThat(text(item.data(), "date")).startsWith("2026-09"));
    }

    @Test
    void logs_whole_response() throws IOException {
        Map<DataKind, List<ItemDto>> all = controller.all(null);

        log.info("GET /api/data:\n{}", objectMapper.writeValueAsString(all));

        assertThat(all).isNotEmpty();
    }

    @Test
    void serves_every_kind_with_all_collected_items() {
        assertThat(controller.all(null))
                .hasEntrySatisfying(DataKind.SCHEDULE, items -> assertThat(items).hasSize(SCHEDULE_ENTRIES))
                .hasEntrySatisfying(DataKind.TIMETABLE, items -> assertThat(items).hasSize(TIMETABLE_LESSONS))
                .hasEntrySatisfying(DataKind.ANNOUNCEMENTS, items -> assertThat(items).hasSize(ANNOUNCEMENTS))
                .hasEntrySatisfying(DataKind.GRADES, items -> assertThat(items).hasSize(GRADES_AND_SUBJECTS))
                .hasEntrySatisfying(DataKind.ATTENDANCE, items -> assertThat(items).hasSize(ATTENDANCE_ENTRIES))
                .hasEntrySatisfying(DataKind.INBOX, items -> assertThat(items).hasSize(INBOX_MESSAGES))
                .hasEntrySatisfying(DataKind.EVENTS, items -> assertThat(items).hasSize(EVENTS));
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
        assertThat(controller.ofKind(DataKind.SCHEDULE, null))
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
        assertThat(controller.ofKind(DataKind.ANNOUNCEMENTS, null)).extracting(item -> text(item.data(), "author")).contains("Jan Kowalski");
        assertThat(text(item(DataKind.ATTENDANCE, "attendance:2026-10-06:5").data(), "type")).isEqualTo("LATE");
        JsonNode unread = item(DataKind.INBOX, "message:1000003").data();
        assertThat(text(unread, "topic")).isEqualTo("Wycieczka do muzeum");
        assertThat(unread.get("readAt")).isNull();
    }

    @Test
    void serves_collected_items_as_added_changes_within_period() {
        int collected = SCHEDULE_ENTRIES + TIMETABLE_LESSONS + ANNOUNCEMENTS + GRADES_AND_SUBJECTS + ATTENDANCE_ENTRIES + INBOX_MESSAGES
                + EVENTS;

        assertThat(controller.changes(Duration.ofDays(2))).hasSize(collected)
                .allSatisfy(change -> assertThat(change.change()).isEqualTo(ChangeType.ADDED));
        assertThat(controller.changes(Duration.ofHours(12))).isEmpty();
    }

    private ItemDto item(DataKind kind, String key) {
        return controller.ofKind(kind, null).stream()
                .filter(item -> key.equals(item.key()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No " + kind + " item " + key));
    }

    private static String text(JsonNode node, String field) {
        return node.get(field).getStringValue();
    }
}
