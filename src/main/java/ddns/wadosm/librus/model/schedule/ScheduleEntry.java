package ddns.wadosm.librus.model.schedule;

import java.time.LocalDate;

public sealed interface ScheduleEntry
        permits LessonEvent, TeacherAbsence, ParentMeeting, CancelledLesson, Substitution, SchoolNotice, UnrecognizedEntry {

    LocalDate date();
}
