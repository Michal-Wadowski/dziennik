package ddns.wadosm.sync;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.model.grade.SubjectSummary;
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
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.Hashes;
import ddns.wadosm.store.SyncItem;
import jakarta.inject.Singleton;

import java.util.stream.Stream;

/**
 * Turns models into sync items. Keys use Librus ids where there are any; otherwise they are built from the fields that
 * identify an item, so that editing its other fields is an update rather than a removal and addition.
 */
@Singleton
public class SyncItems {

    private static final String SEPARATOR = ":";

    public SyncItem scheduleEntry(ScheduleEntry entry, String scope) {
        return switch (entry) {
            case LessonEvent event -> item(key("event", event.id()), scope, event);
            case TeacherAbsence absence -> item(key("absence", absence.id(), absence.date()), scope, absence);
            case SchoolNotice notice -> item(key("notice", notice.id(), notice.date()), scope, notice);
            case ParentMeeting meeting -> item(key("meeting", meeting.date(), meeting.time()), scope, meeting);
            case CancelledLesson cancelled -> item(key("cancelled", cancelled.date(), cancelled.lessonNumber()), scope, cancelled);
            case Substitution substitution -> item(key("substitution", substitution.date(), substitution.lessonNumber()), scope, substitution);
            case UnrecognizedEntry unrecognized ->
                    item(key("unrecognized", unrecognized.date(), Hashes.shortHash(unrecognized.text())), scope, unrecognized);
        };
    }

    public SyncItem timetableLesson(TimetableLesson lesson, String scope) {
        return item(key("lesson", lesson.date(), lesson.lessonNumber(), lesson.subject()), scope, lesson);
    }

    public SyncItem announcement(Announcement announcement) {
        return item(key("announcement", announcement.publishedOn(), Hashes.shortHash(announcement.title())), DataKind.WHOLE_SET, announcement);
    }

    public Stream<SyncItem> subjectGrades(SubjectGrades subject) {
        SubjectSummary summary = new SubjectSummary(subject.subject(), subject.firstPeriodGrade(), subject.secondPeriodGrade(),
                subject.finalGrade());
        return Stream.concat(
                Stream.of(item(key("subject", subject.subject()), DataKind.WHOLE_SET, summary)),
                subject.grades().stream()
                        .map(grade -> item(key(grade.formative() ? "formative" : "grade", grade.id()), DataKind.WHOLE_SET,
                                new SubjectGrade(subject.subject(), grade))));
    }

    public SyncItem attendance(AttendanceEntry entry) {
        return item(key("attendance", entry.date(), entry.lessonNumber()), DataKind.WHOLE_SET, entry);
    }

    public SyncItem message(MessageSummary message) {
        return item(key("message", message.id()), DataKind.WHOLE_SET, message);
    }

    private static SyncItem item(String key, String scope, Record model) {
        return new SyncItem(key, scope, model);
    }

    private static String key(Object... parts) {
        return String.join(SEPARATOR, Stream.of(parts).map(String::valueOf).toList());
    }
}
