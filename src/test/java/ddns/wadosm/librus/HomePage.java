package ddns.wadosm.librus;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HomePage {

    public static final String PATH = "/rodzic/index";

    private static final Pattern LUCKY_NUMBER = Pattern.compile("class=\"luckyNumber\">&nbsp;<b>(\\d+)</b>");

    private HomePage() {
    }

    public static Optional<String> luckyNumber(String html) {
        Matcher matcher = LUCKY_NUMBER.matcher(html);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
