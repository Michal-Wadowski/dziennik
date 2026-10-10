package ddns.wadosm.librus.parser;

import jakarta.inject.Singleton;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts the CSRF token synergia embeds in page scripts ({@code var csrfTokenValue = "..."}); forms of that page require it.
 */
@Singleton
public class CsrfTokenParser implements HtmlParser<String> {

    private static final Pattern CSRF_TOKEN = Pattern.compile("var\\s+csrfTokenValue\\s*=\\s*[\"']([^\"']+)[\"']");

    @Override
    public String parse(String html) {
        Matcher matcher = CSRF_TOKEN.matcher(html);
        if (!matcher.find()) {
            throw new LibrusContentException("No CSRF token in page");
        }
        return matcher.group(1);
    }
}
