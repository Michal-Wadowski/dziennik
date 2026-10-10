package ddns.wadosm.librus.parser;

import org.jsoup.Jsoup;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Plain text of Librus HTML snippets, where lines are separated by {@code <br>}.
 */
public final class HtmlText {

    private static final Pattern LINE_BREAK = Pattern.compile("<br\\s*/?>", Pattern.CASE_INSENSITIVE);
    private static final String NON_BREAKING_SPACE = " ";

    private HtmlText() {
    }

    /**
     * Lines with entities decoded and whitespace collapsed; blank lines are kept as empty strings.
     */
    public static List<String> lines(String html) {
        return Stream.of(LINE_BREAK.split(html, -1))
                .map(part -> normalize(Jsoup.parseBodyFragment(part).text()))
                .toList();
    }

    public static String normalize(String text) {
        return text.replace(NON_BREAKING_SPACE, " ").strip();
    }
}
