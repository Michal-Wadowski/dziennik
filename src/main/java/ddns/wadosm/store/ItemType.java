package ddns.wadosm.store;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.grade.SubjectGrade;
import ddns.wadosm.librus.model.grade.SubjectSummary;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.timeline.TimelineEvent;

import java.util.stream.Stream;

/**
 * The finite set of data types kept in the store, each bound to its model.
 */
public enum ItemType {

    LESSON_EVENT(LessonEvent.class),
    TEACHER_ABSENCE(TeacherAbsence.class),
    PARENT_MEETING(ParentMeeting.class),
    CANCELLED_LESSON(CancelledLesson.class),
    SUBSTITUTION(Substitution.class),
    SCHOOL_NOTICE(SchoolNotice.class),
    UNRECOGNIZED_ENTRY(UnrecognizedEntry.class),
    TIMETABLE_LESSON(TimetableLesson.class),
    ANNOUNCEMENT(Announcement.class),
    SUBJECT_SUMMARY(SubjectSummary.class),
    SUBJECT_GRADE(SubjectGrade.class),
    ATTENDANCE_ENTRY(AttendanceEntry.class),
    MESSAGE_SUMMARY(MessageSummary.class),
    TIMELINE_EVENT(TimelineEvent.class);

    private final Class<? extends Record> modelClass;

    ItemType(Class<? extends Record> modelClass) {
        this.modelClass = modelClass;
    }

    public Class<? extends Record> modelClass() {
        return modelClass;
    }

    public static ItemType of(Record model) {
        return Stream.of(values())
                .filter(type -> type.modelClass == model.getClass())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Not a stored data type: " + model.getClass().getName()));
    }

    /**
     * Type as written in a document; documents written before this enum hold the model's simple class name.
     */
    public static ItemType fromStored(String name) {
        return Stream.of(values())
                .filter(type -> type.name().equals(name) || type.modelClass.getSimpleName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown stored data type: " + name));
    }
}
