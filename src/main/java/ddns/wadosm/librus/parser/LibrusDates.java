package ddns.wadosm.librus.parser;

import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LibrusDates {

    private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private LibrusDates() {
    }

    /**
     * Date at the start of texts like "2026-09-30 (śr.)" - Librus appends the day of week.
     */
    public static LocalDate leadingDate(String text) {
        Matcher matcher = ISO_DATE.matcher(text.strip());
        if (!matcher.lookingAt()) {
            throw new LibrusContentException("Not a date: " + text);
        }
        return LocalDate.parse(matcher.group());
    }
}
