package ddns.wadosm.librus.parser.schedule;

import ddns.wadosm.librus.model.schedule.Schedule;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.LibrusContentException;
import jakarta.inject.Singleton;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Parses the "Terminarz" page. The month is read from the page's month/year selectors, so a month switch that silently
 * failed can be detected by the caller.
 */
@Singleton
public class ScheduleParser implements HtmlParser<Schedule> {

    private static final String CALENDAR_DAYS = "table.kalendarz div.kalendarz-dzien";
    private static final String DAY_NUMBER = "div.kalendarz-numer-dnia";
    private static final String DAY_ENTRIES = "table td";
    private static final String SELECTED_MONTH = "select[name=miesiac] option[selected]";
    private static final String SELECTED_YEAR = "select[name=rok] option[selected]";
    private static final String VALUE_ATTRIBUTE = "value";

    private final ScheduleEntryParser entryParser = new ScheduleEntryParser();

    @Override
    public Schedule parse(String html) {
        Document page = Jsoup.parse(html);
        YearMonth month = month(page);
        List<ScheduleEntry> entries = page.select(CALENDAR_DAYS).stream()
                .flatMap(day -> cells(day, month))
                .map(entryParser::parse)
                .toList();
        return new Schedule(month, entries);
    }

    private static YearMonth month(Document page) {
        return selectedValue(page, SELECTED_YEAR)
                .flatMap(year -> selectedValue(page, SELECTED_MONTH).map(month -> YearMonth.of(year, month)))
                .orElseThrow(() -> new LibrusContentException("No schedule calendar in page"));
    }

    private static Optional<Integer> selectedValue(Document page, String selector) {
        return Optional.ofNullable(page.selectFirst(selector))
                .map(option -> Integer.parseInt(option.attr(VALUE_ATTRIBUTE).strip()));
    }

    private static Stream<ScheduleCell> cells(Element day, YearMonth month) {
        LocalDate date = month.atDay(Integer.parseInt(day.selectFirst(DAY_NUMBER).text().strip()));
        return day.select(DAY_ENTRIES).stream()
                .map(cell -> new ScheduleCell(date, cell));
    }
}
