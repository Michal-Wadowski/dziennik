package ddns.wadosm.store;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectSummary;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.timeline.EventType;
import ddns.wadosm.timeline.TimelineEvent;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ItemCodecTest {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 9);
    private static final String TEACHER = "Nowak Anna";

    private final ItemCodec codec = new ItemCodec(ObjectMapper.getDefault());

    @ParameterizedTest
    @MethodSource("oneOfEveryType")
    void reads_back_what_it_writes(Record model) {
        ItemType type = ItemType.of(model);

        assertThat(codec.read(type, codec.json(model))).isEqualTo(model);
    }

    @ParameterizedTest
    @MethodSource("oneOfEveryType")
    void hashes_equal_content_equally(Record model) {
        assertThat(codec.contentHash(model)).isEqualTo(codec.contentHash(codec.read(ItemType.of(model), codec.json(model))));
    }

    static Stream<Record> oneOfEveryType() {
        Grade grade = new Grade(3224658, 1, "5", Optional.empty(), "Kartkówka", DAY, TEACHER, TEACHER, Optional.of("Komentarz"),
                Optional.of("1 (Kartkówka)"), false);
        return Stream.of(
                new LessonEvent(10713784, DAY, 5, Optional.empty(), Optional.of("Historia"), EventCategory.TEST, "Sprawdzian", "4b SP000", Optional.empty(),
                        TEACHER, "Opis\nDruga linia", LocalDateTime.of(2026, 10, 2, 10, 3, 27)),
                new TeacherAbsence(3098711, DAY, TEACHER, Optional.of(new TimeRange(LocalTime.of(8, 55), LocalTime.of(13, 35)))),
                new ParentMeeting(DAY, "Zebranie", LocalTime.of(17, 30), "4b SP000", Optional.of("62"), TEACHER, "Opis",
                        LocalDateTime.of(2026, 9, 2, 10, 24, 54)),
                new CancelledLesson(DAY, "Piotr Kamiński", 6, "Muzyka"),
                new Substitution(DAY, "Ola Kozłowska", 3, "Język polski"),
                new SchoolNotice(3066263, DAY, "Rozpoczęcie roku szkolnego"),
                new UnrecognizedEntry(DAY, "Coś nowego"),
                new TimetableLesson(DAY, 1, LocalTime.of(8, 0), LocalTime.of(8, 45), "Informatyka", TEACHER, Optional.of("53")),
                new Announcement("Tytuł", "Anna Nowak", DAY, "Treść\n\nPodpis"),
                new SubjectSummary("Matematyka", Optional.of("5"), Optional.empty(), Optional.empty()),
                new SubjectGrade("Matematyka", grade),
                new AttendanceEntry(DAY, 1, 5, AttendanceType.LATE, "sp", "spóźnienie", "Historia", TEACHER, TEACHER, false),
                new MessageSummary(1000003, "Anna Nowak", "Wycieczka", "Podgląd", LocalDateTime.of(2026, 10, 9, 14, 5, 12), Optional.empty(),
                        true),
                new TimelineEvent(EventType.ATTENDANCE, "attendance:2026-10-06:5", DAY, Optional.of(LocalTime.of(11, 45)), "Historia",
                        TEACHER, "spóźnienie"));
    }
}
