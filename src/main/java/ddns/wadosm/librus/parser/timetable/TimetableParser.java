package ddns.wadosm.librus.parser.timetable;

import ddns.wadosm.librus.model.timetable.Timetable;
import ddns.wadosm.librus.model.timetable.TimetableLesson;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.HtmlText;
import ddns.wadosm.librus.parser.LibrusContentException;
import jakarta.inject.Singleton;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Parses the timetable page ("Plan lekcji"). Rows are lesson numbers, columns are days; a lesson cell carries its date
 * and hours as data attributes and holds "subject" and "-Teacher Name s. room" lines.
 */
@Singleton
public class TimetableParser implements HtmlParser<Timetable> {

    private static final String SELECTED_WEEK = "select[name=tydzien] option[selected]";
    private static final String TIMETABLE_ROWS = "table.plan-lekcji tr";
    private static final String LESSON_CELLS = "td[data-date]";
    private static final String LESSON = "div.text";
    private static final String SUBJECT = "b";
    private static final String DATE_ATTRIBUTE = "data-date";
    private static final String FROM_ATTRIBUTE = "data-time_from";
    private static final String TO_ATTRIBUTE = "data-time_to";
    private static final Pattern TEACHER_AND_ROOM = Pattern.compile("-?\\s*(.+?)(?:\\s+s\\.\\s*(.+))?");
    private static final Pattern LESSON_NUMBER = Pattern.compile("\\d+");
    private static final int LESSON_NUMBER_CELL = 0;
    private static final int DETAIL_LINE = 1;

    @Override
    public Timetable parse(String html) {
        Document page = Jsoup.parse(html);
        TimetableWeek week = Optional.ofNullable(page.selectFirst(SELECTED_WEEK))
                .map(option -> TimetableWeek.fromFormValue(option.attr("value")))
                .orElseThrow(() -> new LibrusContentException("No timetable week in page"));
        List<TimetableLesson> lessons = page.select(TIMETABLE_ROWS).stream()
                .filter(row -> !row.select(LESSON_CELLS).isEmpty())
                .flatMap(TimetableParser::lessons)
                .sorted(Comparator.comparing(TimetableLesson::date).thenComparing(TimetableLesson::lessonNumber))
                .toList();
        return new Timetable(week, lessons);
    }

    private static Stream<TimetableLesson> lessons(Element row) {
        String number = HtmlText.normalize(row.child(LESSON_NUMBER_CELL).text());
        if (!LESSON_NUMBER.matcher(number).matches()) {
            throw new LibrusContentException("Timetable row without lesson number: " + number);
        }
        int lessonNumber = Integer.parseInt(number);
        return row.select(LESSON_CELLS).stream()
                .flatMap(cell -> cell.select(LESSON).stream()
                        .map(lesson -> lesson(cell, lesson, lessonNumber)));
    }

    // A cell may hold several lessons (e.g. groups), each in its own block
    private static TimetableLesson lesson(Element cell, Element lesson, int lessonNumber) {
        List<String> lines = HtmlText.lines(lesson.html()).stream()
                .filter(line -> !line.isEmpty())
                .toList();
        String subject = Optional.ofNullable(lesson.selectFirst(SUBJECT))
                .map(element -> HtmlText.normalize(element.text()))
                .orElseGet(() -> lines.isEmpty() ? "" : lines.getFirst());
        Matcher teacherAndRoom = TEACHER_AND_ROOM.matcher(lines.size() > DETAIL_LINE ? lines.get(DETAIL_LINE) : "");
        boolean hasDetail = teacherAndRoom.matches();
        return new TimetableLesson(
                LocalDate.parse(cell.attr(DATE_ATTRIBUTE)),
                lessonNumber,
                LocalTime.parse(cell.attr(FROM_ATTRIBUTE)),
                LocalTime.parse(cell.attr(TO_ATTRIBUTE)),
                subject,
                hasDetail ? teacherAndRoom.group(1).strip() : "",
                hasDetail ? Optional.ofNullable(teacherAndRoom.group(2)).map(String::strip) : Optional.empty());
    }
}
