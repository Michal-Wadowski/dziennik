package ddns.wadosm.librus.parser.schedule;

import ddns.wadosm.librus.parser.HtmlText;
import org.jsoup.nodes.Element;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One entry of a calendar day. Its content is a few lines separated by {@code <br>}; details of lesson events and
 * parent meetings are in the title (tooltip) attribute, which holds escaped HTML of the same form.
 */
record ScheduleCell(LocalDate date, Element element) {

    static final String LESSON_EVENT_DETAILS = "szczegoly";
    static final String SCHOOL_DETAILS = "szczegoly_wolne";

    private static final Pattern DETAILS_LINK = Pattern.compile("/terminarz/(\\w+)/(\\d+)");
    private static final String SUBJECT_SELECTOR = "span.przedmiot";
    private static final String TITLE_ATTRIBUTE = "title";
    private static final String ONCLICK_ATTRIBUTE = "onclick";

    List<String> lines() {
        return lines(element.html());
    }

    Optional<String> firstLine() {
        return lines().stream().findFirst();
    }

    /**
     * Value of the first line starting with the label, e.g. "Sala:" gives "70" for "Sala: 70".
     */
    Optional<String> value(String label) {
        return lines().stream()
                .filter(line -> line.startsWith(label))
                .map(line -> line.substring(label.length()).strip())
                .findFirst();
    }

    Optional<String> subject() {
        return Optional.ofNullable(element.selectFirst(SUBJECT_SELECTOR))
                .map(Element::text)
                .map(HtmlText::normalize);
    }

    List<String> titleLines() {
        return lines(element.attr(TITLE_ATTRIBUTE));
    }

    Optional<Long> detailsId(String detailsKind) {
        Matcher matcher = DETAILS_LINK.matcher(element.attr(ONCLICK_ATTRIBUTE));
        return matcher.find() && matcher.group(1).equals(detailsKind)
                ? Optional.of(Long.parseLong(matcher.group(2)))
                : Optional.empty();
    }

    String text() {
        return String.join(" ", lines());
    }

    private static List<String> lines(String html) {
        return HtmlText.lines(html).stream()
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
