package ddns.wadosm.librus.parser.schedule;

import ddns.wadosm.librus.model.schedule.CancelledLesson;
import ddns.wadosm.librus.model.schedule.EventCategory;
import ddns.wadosm.librus.model.schedule.LessonEvent;
import ddns.wadosm.librus.model.schedule.ParentMeeting;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.schedule.SchoolNotice;
import ddns.wadosm.librus.model.schedule.Substitution;
import ddns.wadosm.librus.model.schedule.TeacherAbsence;
import ddns.wadosm.librus.model.schedule.TimeRange;
import ddns.wadosm.librus.model.schedule.UnrecognizedEntry;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Recognizes the kind of a calendar entry by its markers (details link, leading label) and parses it.
 * Entries that are unknown or malformed become {@link UnrecognizedEntry}, so one odd entry does not fail the whole month.
 */
@Slf4j
class ScheduleEntryParser {

    private static final String LESSON_NUMBER = "Nr lekcji:";
    private static final String EVENT_TIME = "Czas:";
    private static final String ROOM = "Sala:";
    private static final String TEACHER = "Nauczyciel:";
    private static final String HOURS = "Godziny:";
    private static final String MEETING_TIME = "godz.:";
    private static final String ABSENCE_LABEL = "Nieobecność:";
    private static final String PARENT_MEETING_LABEL = "Wywiadówka:";
    private static final String CANCELLED_LESSON_LABEL = "Odwołane zajęcia";
    private static final String CATEGORY_SEPARATOR = ",";
    private static final Pattern HOURS_RANGE = Pattern.compile("(\\d{1,2}:\\d{2}) do (\\d{1,2}:\\d{2})");
    private static final Pattern EVENT_TIME_RANGE = Pattern.compile("(\\d{1,2}:\\d{2}) - (\\d{1,2}:\\d{2})");
    private static final Pattern TEACHER_ON_LESSON = Pattern.compile("(.+) na lekcji nr: (\\d+) \\((.+)\\)");
    private static final Pattern SUBSTITUTION = Pattern.compile("Zastępstwo z " + TEACHER_ON_LESSON.pattern());
    private static final int NOT_A_LESSON = 0;
    private static final int CATEGORY_LINE = 1;
    private static final int CLASS_NAME_LINE = 2;
    private static final int CANCELLED_LESSON_LINE = 1;

    private final List<Function<ScheduleCell, Optional<? extends ScheduleEntry>>> parsers = List.of(
            this::lessonEvent,
            this::teacherAbsence,
            this::parentMeeting,
            this::cancelledLesson,
            this::substitution,
            this::schoolNotice);

    ScheduleEntry parse(ScheduleCell cell) {
        try {
            return parsers.stream()
                    .flatMap(parser -> parser.apply(cell).stream())
                    .<ScheduleEntry>map(ScheduleEntry.class::cast)
                    .findFirst()
                    .orElseGet(() -> unrecognized(cell));
        } catch (RuntimeException e) {
            log.warn("Malformed schedule entry on {}: {}", cell.date(), cell.text(), e);
            return new UnrecognizedEntry(cell.date(), cell.text());
        }
    }

    private Optional<LessonEvent> lessonEvent(ScheduleCell cell) {
        return cell.detailsId(ScheduleCell.LESSON_EVENT_DETAILS)
                .flatMap(id -> EventDetails.from(cell.titleLines()).map(details -> {
                    List<String> lines = cell.lines();
                    Optional<String> subject = cell.subject();
                    String categoryLabel = categoryLabel(lines.get(CATEGORY_LINE), subject);
                    return new LessonEvent(
                            id,
                            cell.date(),
                            lessonNumber(cell),
                            cell.value(EVENT_TIME).map(time -> timeRange(EVENT_TIME_RANGE, time)),
                            subject,
                            EventCategory.fromLabel(categoryLabel),
                            categoryLabel,
                            lines.get(CLASS_NAME_LINE),
                            cell.value(ROOM),
                            details.teacher(),
                            details.description(),
                            details.addedAt());
                }));
    }

    // An event outside lessons, e.g. a school trip, has "Czas: 09:00 - 12:30" instead of "Nr lekcji: 0"
    private static int lessonNumber(ScheduleCell cell) {
        return cell.value(LESSON_NUMBER)
                .map(Integer::parseInt)
                .or(() -> cell.value(EVENT_TIME).map(time -> NOT_A_LESSON))
                .orElseThrow();
    }

    // "Język polski, Sprawdzian" with a subject, just "Sprawdzian" without
    private static String categoryLabel(String line, Optional<String> subject) {
        return subject
                .map(name -> line.substring(name.length()).replaceFirst("^\\s*" + CATEGORY_SEPARATOR, "").strip())
                .orElse(line);
    }

    private Optional<TeacherAbsence> teacherAbsence(ScheduleCell cell) {
        return cell.firstLine()
                .filter(ABSENCE_LABEL::equals)
                .map(label -> new TeacherAbsence(
                        cell.detailsId(ScheduleCell.SCHOOL_DETAILS).orElseThrow(),
                        cell.date(),
                        cell.value(TEACHER).orElseThrow(),
                        cell.value(HOURS).map(hours -> timeRange(HOURS_RANGE, hours))));
    }

    private static TimeRange timeRange(Pattern range, String hours) {
        Matcher matcher = range.matcher(hours);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Unexpected hours: " + hours);
        }
        return new TimeRange(LocalTime.parse(padHour(matcher.group(1))), LocalTime.parse(padHour(matcher.group(2))));
    }

    private static String padHour(String time) {
        return time.length() == "0:00".length() ? "0" + time : time;
    }

    private Optional<ParentMeeting> parentMeeting(ScheduleCell cell) {
        return cell.firstLine()
                .filter(line -> line.startsWith(PARENT_MEETING_LABEL))
                .flatMap(line -> EventDetails.from(cell.titleLines()).map(details -> new ParentMeeting(
                        cell.date(),
                        line.substring(PARENT_MEETING_LABEL.length()).strip(),
                        LocalTime.parse(padHour(cell.value(MEETING_TIME).orElseThrow())),
                        cell.lines().get(CLASS_NAME_LINE),
                        cell.value(ROOM),
                        details.teacher(),
                        details.description(),
                        details.addedAt())));
    }

    private Optional<CancelledLesson> cancelledLesson(ScheduleCell cell) {
        return cell.firstLine()
                .filter(CANCELLED_LESSON_LABEL::equals)
                .map(label -> match(TEACHER_ON_LESSON, cell.lines().get(CANCELLED_LESSON_LINE)))
                .map(matcher -> new CancelledLesson(cell.date(), matcher.group(1), Integer.parseInt(matcher.group(2)), matcher.group(3)));
    }

    private Optional<Substitution> substitution(ScheduleCell cell) {
        return cell.firstLine()
                .map(SUBSTITUTION::matcher)
                .filter(Matcher::matches)
                .map(matcher -> new Substitution(cell.date(), matcher.group(1), Integer.parseInt(matcher.group(2)), matcher.group(3)));
    }

    private Optional<SchoolNotice> schoolNotice(ScheduleCell cell) {
        return cell.detailsId(ScheduleCell.SCHOOL_DETAILS)
                .map(id -> new SchoolNotice(id, cell.date(), cell.text()));
    }

    private static Matcher match(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Unexpected entry: " + text);
        }
        return matcher;
    }

    private static UnrecognizedEntry unrecognized(ScheduleCell cell) {
        log.warn("Unrecognized schedule entry on {}: {}", cell.date(), cell.text());
        return new UnrecognizedEntry(cell.date(), cell.text());
    }
}
