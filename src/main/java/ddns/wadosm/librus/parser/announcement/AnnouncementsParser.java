package ddns.wadosm.librus.parser.announcement;

import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.HtmlText;
import ddns.wadosm.librus.parser.LibrusContentException;
import jakarta.inject.Singleton;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Parses the "Ogłoszenia" notice board. Each announcement is a table with a title header and labelled rows.
 */
@Singleton
public class AnnouncementsParser implements HtmlParser<Announcements> {

    private static final String BOARD_HEADING = "div.container.static h2.inside";
    private static final String BOARD_HEADING_PREFIX = "Ogłoszenia";
    private static final String ANNOUNCEMENT_TABLES = "div.container-background table.decorated";
    private static final String TITLE = "thead td";
    private static final String ROWS = "tbody tr";
    private static final String LABEL = "th";
    private static final String VALUE = "td";
    private static final String AUTHOR = "Dodał";
    private static final String PUBLISHED_ON = "Data publikacji";
    private static final String CONTENT = "Treść";

    @Override
    public Announcements parse(String html) {
        Document page = Jsoup.parse(html);
        requireBoard(page);
        return new Announcements(page.select(ANNOUNCEMENT_TABLES).stream()
                .map(AnnouncementsParser::announcement)
                .toList());
    }

    private static void requireBoard(Document page) {
        Optional.ofNullable(page.selectFirst(BOARD_HEADING))
                .map(Element::text)
                .filter(heading -> heading.startsWith(BOARD_HEADING_PREFIX))
                .orElseThrow(() -> new LibrusContentException("No announcements board in page"));
    }

    private static Announcement announcement(Element table) {
        String title = HtmlText.normalize(table.selectFirst(TITLE).text());
        Map<String, Element> values = table.select(ROWS).stream()
                .filter(row -> row.selectFirst(LABEL) != null && row.selectFirst(VALUE) != null)
                .collect(Collectors.toMap(
                        row -> HtmlText.normalize(row.selectFirst(LABEL).text()),
                        row -> row.selectFirst(VALUE),
                        (first, duplicate) -> first));
        return new Announcement(
                title,
                HtmlText.normalize(value(values, AUTHOR, title).text()),
                LocalDate.parse(HtmlText.normalize(value(values, PUBLISHED_ON, title).text())),
                String.join("\n", HtmlText.lines(value(values, CONTENT, title).html())).strip());
    }

    private static Element value(Map<String, Element> values, String label, String title) {
        return Optional.ofNullable(values.get(label))
                .orElseThrow(() -> new LibrusContentException("Announcement '" + title + "' has no " + label));
    }
}
