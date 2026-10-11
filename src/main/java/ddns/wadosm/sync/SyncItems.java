package ddns.wadosm.sync;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.Hashes;
import ddns.wadosm.store.SyncItem;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.stream.Stream;

/**
 * Turns models into sync items. Keys use Librus ids where there are any; otherwise they are built from the fields that
 * identify an item, so that editing its other fields is an update rather than a removal and addition.
 */
@Singleton
@RequiredArgsConstructor
public class SyncItems {

    public static final String WHOLE_SET = "all";
    private static final String SEPARATOR = ":";

    private final ObjectMapper objectMapper;

    public SyncItem scheduleEntry(ScheduleEntry entry, String scope) {
        String key = switch (entry) {
            case LessonEvent event -> key("event", event.id());
            case TeacherAbsence absence -> key("absence", absence.id(), absence.date());
            case SchoolNotice notice -> key("notice", notice.id(), notice.date());
            case ParentMeeting meeting -> key("meeting", meeting.date(), meeting.time());
            case CancelledLesson cancelled -> key("cancelled", cancelled.date(), cancelled.lessonNumber());
            case Substitution substitution -> key("substitution", substitution.date(), substitution.lessonNumber());
            case UnrecognizedEntry unrecognized -> key("unrecognized", unrecognized.date(), Hashes.shortHash(unrecognized.text()));
        };
        return item(key, scope, entry);
    }

    public SyncItem timetableLesson(TimetableLesson lesson, String scope) {
        return item(key("lesson", lesson.date(), lesson.lessonNumber(), lesson.subject()), scope, lesson);
    }

    public SyncItem announcement(Announcement announcement) {
        return item(key("announcement", announcement.publishedOn(), Hashes.shortHash(announcement.title())), WHOLE_SET, announcement);
    }

    public Stream<SyncItem> subjectGrades(SubjectGrades subject) {
        SubjectSummary summary = new SubjectSummary(subject.subject(), subject.firstPeriodGrade(), subject.secondPeriodGrade(),
                subject.finalGrade());
        return Stream.concat(
                Stream.of(item(key("subject", subject.subject()), WHOLE_SET, summary)),
                subject.grades().stream()
                        .map(grade -> item(key(grade.formative() ? "formative" : "grade", grade.id()), WHOLE_SET,
                                new SubjectGrade(subject.subject(), grade))));
    }

    public SyncItem attendance(AttendanceEntry entry) {
        return item(key("attendance", entry.date(), entry.lessonNumber()), WHOLE_SET, entry);
    }

    public SyncItem message(MessageSummary message) {
        return item(key("message", message.id()), WHOLE_SET, message);
    }

    private SyncItem item(String key, String scope, Object model) {
        try {
            return new SyncItem(key, scope, model.getClass().getSimpleName(), objectMapper.writeValueAsString(model));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot serialize " + key, e);
        }
    }

    private static String key(Object... parts) {
        return String.join(SEPARATOR, Stream.of(parts).map(String::valueOf).toList());
    }
}
