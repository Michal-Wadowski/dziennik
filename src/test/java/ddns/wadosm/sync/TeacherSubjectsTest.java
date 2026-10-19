package ddns.wadosm.sync;

import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.InMemoryDataStore;
import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.SyncItem;
import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

class TeacherSubjectsTest {

    private static final String WEEK = "2026-10-05_2026-10-11";
    private static final LocalDate DAY = LocalDate.of(2026, 10, 6);
    private static final String SCIENCE_TEACHER = "Gromadzka Natalia";
    private static final String CLASS_TEACHER = "Flis-Czerniawska Marzena";

    private final InMemoryDataStore store = new InMemoryDataStore();
    private UnaryOperator<ScheduleEntry> guesser;

    @BeforeEach
    void collectTimetable() {
        List<SyncItem> lessons = List.of(
                lesson(1, "Przyroda", SCIENCE_TEACHER),
                lesson(2, "Matematyka", CLASS_TEACHER),
                lesson(3, "Matematyka", CLASS_TEACHER),
                lesson(4, "Zajęcia z wychowawcą", CLASS_TEACHER));
        new Synchronizer(store, new ItemCodec(ObjectMapper.getDefault()), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))
                .sync(DataKind.TIMETABLE, Set.of(WEEK), lessons);
        guesser = new TeacherSubjects(store).subjectGuesser();
    }

    @Test
    void guesses_subject_of_event_without_one_from_its_teacher() {
        assertThat(guesser.apply(event(Optional.empty(), SCIENCE_TEACHER)))
                .isEqualTo(event(Optional.of("Przyroda"), SCIENCE_TEACHER));
    }

    @Test
    void guesses_subject_the_teacher_teaches_most() {
        assertThat(guesser.apply(event(Optional.empty(), CLASS_TEACHER)))
                .isEqualTo(event(Optional.of("Matematyka"), CLASS_TEACHER));
    }

    @Test
    void keeps_subject_given_by_teacher() {
        LessonEvent trip = event(Optional.of("Zajęcia z wychowawcą"), CLASS_TEACHER);

        assertThat(guesser.apply(trip)).isEqualTo(trip);
    }

    @Test
    void leaves_event_without_subject_when_teacher_not_in_timetable() {
        LessonEvent event = event(Optional.empty(), "Nowak Anna");

        assertThat(guesser.apply(event)).isEqualTo(event);
    }

    @Test
    void leaves_other_entries_untouched() {
        SchoolNotice notice = new SchoolNotice(1, DAY, "Dzień wolny");

        assertThat(guesser.apply(notice)).isEqualTo(notice);
    }

    private static SyncItem lesson(int number, String subject, String teacher) {
        return new SyncItem("lesson:" + number, WEEK,
                new TimetableLesson(DAY, number, LocalTime.of(8, 0), LocalTime.of(8, 45), subject, teacher, Optional.empty()));
    }

    private static LessonEvent event(Optional<String> subject, String teacher) {
        return new LessonEvent(10734567, DAY, 0, Optional.empty(), subject, EventCategory.TEST, "Sprawdzian", "4b SP000",
                Optional.empty(), teacher, "Przyroda, dział 1", LocalDateTime.of(2026, 10, 1, 8, 0, 0));
    }
}
