package ddns.wadosm.service;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.store.StoredItem;
import ddns.wadosm.timeline.TimelineEvent;

import java.util.Optional;

/**
 * The person an item is about or comes from. Exhaustive over item types, so a new type has to decide here.
 */
final class ItemTeachers {

    private ItemTeachers() {
    }

    static Optional<String> teacherOf(StoredItem item) {
        return switch (item.type()) {
            case LESSON_EVENT -> item.data(LessonEvent.class).map(LessonEvent::teacher);
            case TEACHER_ABSENCE -> item.data(TeacherAbsence.class).map(TeacherAbsence::teacher);
            case PARENT_MEETING -> item.data(ParentMeeting.class).map(ParentMeeting::teacher);
            case CANCELLED_LESSON -> item.data(CancelledLesson.class).map(CancelledLesson::teacher);
            case SUBSTITUTION -> item.data(Substitution.class).map(Substitution::teacher);
            case TIMETABLE_LESSON -> item.data(TimetableLesson.class).map(TimetableLesson::teacher);
            case ANNOUNCEMENT -> item.data(Announcement.class).map(Announcement::author);
            case SUBJECT_GRADE -> item.data(SubjectGrade.class).map(subjectGrade -> subjectGrade.grade().teacher());
            case ATTENDANCE_ENTRY -> item.data(AttendanceEntry.class).map(AttendanceEntry::teacher);
            case MESSAGE_SUMMARY -> item.data(MessageSummary.class).map(MessageSummary::sender);
            case TIMELINE_EVENT -> item.data(TimelineEvent.class).map(TimelineEvent::teacher);
            case SCHOOL_NOTICE, UNRECOGNIZED_ENTRY, SUBJECT_SUMMARY -> Optional.empty();
        };
    }
}
