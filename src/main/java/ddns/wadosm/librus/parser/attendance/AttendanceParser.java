package ddns.wadosm.librus.parser.attendance;

import ddns.wadosm.librus.model.attendance.Attendance;
import ddns.wadosm.librus.model.attendance.AttendanceEntry;
import ddns.wadosm.librus.model.attendance.AttendanceType;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.HtmlText;
import ddns.wadosm.librus.parser.LabelledText;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.librus.parser.LibrusDates;
import jakarta.inject.Singleton;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the attendance page ("Nieobecności"). Rows are grouped under period headers; each day row has a box per lesson
 * number, and a marked box holds a link whose tooltip describes the entry. Period sum rows are skipped.
 */
@Singleton
public class AttendanceParser implements HtmlParser<Attendance> {

    private static final String ATTENDANCE_TABLE = "table.center.big.decorated";
    private static final String ENTRY_LINK = "p.box a";
    private static final Pattern PERIOD_HEADER = Pattern.compile("Okres (\\d+)");
    private static final Pattern DAY = Pattern.compile("\\d{4}-\\d{2}-\\d{2}.*");
    private static final int DATE_CELL = 0;
    private static final int UNKNOWN_PERIOD = 0;
    private static final String SCHOOL_TRIP_YES = "Tak";

    private static final String TYPE = "Rodzaj:";
    private static final String SUBJECT = "Lekcja:";
    private static final String TEACHER = "Nauczyciel:";
    private static final String LESSON_NUMBER = "Godzina lekcyjna:";
    private static final String SCHOOL_TRIP = "Czy wycieczka:";
    private static final String ADDED_BY = "Dodał:";
    private static final List<String> TOOLTIP_LABELS = List.of(TYPE, "Data:", SUBJECT, TEACHER, LESSON_NUMBER, SCHOOL_TRIP, ADDED_BY);

    @Override
    public Attendance parse(String html) {
        Element table = Optional.ofNullable(Jsoup.parse(html).selectFirst(ATTENDANCE_TABLE))
                .orElseThrow(() -> new LibrusContentException("No attendance table in page"));
        return new Attendance(entries(table));
    }

    // Rows depend on the period header above them, hence the sequential walk
    private static List<AttendanceEntry> entries(Element table) {
        List<AttendanceEntry> entries = new ArrayList<>();
        int period = UNKNOWN_PERIOD;
        for (Element row : table.select("tr")) {
            String firstCell = Optional.ofNullable(row.children().first())
                    .map(cell -> HtmlText.normalize(cell.text()))
                    .orElse("");
            Matcher periodHeader = PERIOD_HEADER.matcher(firstCell);
            if (periodHeader.matches()) {
                period = Integer.parseInt(periodHeader.group(1));
            } else if (DAY.matcher(firstCell).matches()) {
                LocalDate date = LibrusDates.leadingDate(row.child(DATE_CELL).text());
                int rowPeriod = period;
                row.select(ENTRY_LINK).forEach(link -> entries.add(entry(link, date, rowPeriod)));
            }
        }
        return entries;
    }

    private static AttendanceEntry entry(Element link, LocalDate date, int period) {
        Map<String, String> tooltip = LabelledText.values(HtmlText.lines(link.attr("title")), TOOLTIP_LABELS);
        String mark = HtmlText.normalize(link.text());
        return new AttendanceEntry(
                date,
                period,
                Integer.parseInt(required(tooltip, LESSON_NUMBER, date)),
                AttendanceType.fromMark(mark),
                mark,
                required(tooltip, TYPE, date),
                required(tooltip, SUBJECT, date),
                required(tooltip, TEACHER, date),
                required(tooltip, ADDED_BY, date),
                SCHOOL_TRIP_YES.equalsIgnoreCase(tooltip.getOrDefault(SCHOOL_TRIP, "")));
    }

    private static String required(Map<String, String> tooltip, String label, LocalDate date) {
        return Optional.ofNullable(tooltip.get(label))
                .orElseThrow(() -> new LibrusContentException("Attendance entry of " + date + " has no " + label));
    }
}
