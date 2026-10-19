package ddns.wadosm.sync;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.ItemType;
import ddns.wadosm.store.SyncItem;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SyncItemsTest {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 2);
    private static final String OCTOBER = "2026-10";
    private static final LessonEvent EVENT = new LessonEvent(10684183, DAY, 6, Optional.empty(), Optional.of("Język polski"), EventCategory.TEST,
            "Sprawdzian", "4b SP000", Optional.empty(), "Nowak Anna", "Opis", LocalDateTime.of(2026, 9, 25, 11, 38, 2));

    private final SyncItems items = new SyncItems();
    private final ItemCodec codec = new ItemCodec(ObjectMapper.getDefault());

    @Test
    void keys_lesson_event_by_librus_id() {
        SyncItem item = items.scheduleEntry(EVENT, OCTOBER);

        assertThat(item.key()).isEqualTo("event:10684183");
        assertThat(item.scope()).isEqualTo(OCTOBER);
        assertThat(item.type()).isEqualTo(ItemType.LESSON_EVENT);
        assertThat(item.data()).isEqualTo(EVENT);
    }

    @Test
    void writes_dates_and_optionals_as_plain_json_values() {
        String json = codec.json(items.scheduleEntry(EVENT, OCTOBER).data());

        assertThat(json).contains("\"date\":\"2026-10-02\"", "\"addedAt\":\"2026-09-25T11:38:02\"", "\"subject\":\"Język polski\"",
                "\"category\":\"TEST\"");
    }

    @Test
    void keys_multi_day_absence_per_day() {
        TeacherAbsence absence = new TeacherAbsence(3089179, DAY, "Nowak Anna", Optional.empty());

        assertThat(items.scheduleEntry(absence, OCTOBER).key()).isEqualTo("absence:3089179:2026-10-02");
    }

    @Test
    void keys_unrecognized_entry_by_content() {
        SyncItem first = items.scheduleEntry(new UnrecognizedEntry(DAY, "Coś nowego"), OCTOBER);
        SyncItem same = items.scheduleEntry(new UnrecognizedEntry(DAY, "Coś nowego"), OCTOBER);
        SyncItem other = items.scheduleEntry(new UnrecognizedEntry(DAY, "Coś innego"), OCTOBER);

        assertThat(first.key()).startsWith("unrecognized:2026-10-02:").isEqualTo(same.key()).isNotEqualTo(other.key());
    }

    @Test
    void keys_timetable_lesson_by_slot_and_subject() {
        TimetableLesson lesson = new TimetableLesson(DAY, 3, LocalTime.of(9, 55), LocalTime.of(10, 40), "Religia", "Mazur Halina",
                Optional.empty());

        assertThat(items.timetableLesson(lesson, "2026-09-28_2026-10-04").key()).isEqualTo("lesson:2026-10-02:3:Religia");
    }

    @Test
    void keys_announcement_by_date_and_title_so_content_edits_are_updates() {
        SyncItem original = items.announcement(new Announcement("Wycieczka", "Anna Nowak", DAY, "Treść"));
        SyncItem edited = items.announcement(new Announcement("Wycieczka", "Anna Nowak", DAY, "Nowa treść"));

        assertThat(original.key()).isEqualTo(edited.key()).startsWith("announcement:2026-10-02:");
        assertThat(codec.contentHash(original.data())).isNotEqualTo(codec.contentHash(edited.data()));
    }

    @Test
    void splits_subject_into_summary_and_grades_with_subject() {
        Grade grade = new Grade(2131526, 1, "6", Optional.empty(), "zadanie", DAY, "Nowak Anna", "Nowak Anna", Optional.empty(),
                Optional.empty(), false);
        Grade formative = new Grade(49879, 1, "T", Optional.of("85%"), "Test", DAY, "Nowak Anna", "Nowak Anna", Optional.empty(),
                Optional.empty(), true);

        List<SyncItem> subjectItems = items.subjectGrades(new SubjectGrades("Matematyka", List.of(grade, formative), Optional.empty(),
                Optional.empty(), Optional.empty())).toList();

        assertThat(subjectItems).extracting(SyncItem::key).containsExactly("subject:Matematyka", "grade:2131526", "formative:49879");
        assertThat(subjectItems).extracting(SyncItem::type)
                .containsExactly(ItemType.SUBJECT_SUMMARY, ItemType.SUBJECT_GRADE, ItemType.SUBJECT_GRADE);
        assertThat(subjectItems.get(1).data()).isEqualTo(new SubjectGrade("Matematyka", grade));
    }

    @Test
    void keys_attendance_by_day_and_lesson() {
        AttendanceEntry entry = new AttendanceEntry(DAY, 1, 5, AttendanceType.LATE, "sp", "spóźnienie", "Historia", "Nowak Anna",
                "Nowak Anna", false);

        assertThat(items.attendance(entry).key()).isEqualTo("attendance:2026-10-02:5");
    }

    @Test
    void keys_message_by_id() {
        MessageSummary message = new MessageSummary(1000002, "Jan Kowalski", "Temat", "Podgląd", LocalDateTime.of(2026, 10, 2, 8, 30),
                Optional.empty(), false);

        assertThat(items.message(message).key()).isEqualTo("message:1000002");
    }
}
