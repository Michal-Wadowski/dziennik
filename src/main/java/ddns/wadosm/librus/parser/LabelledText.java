package ddns.wadosm.librus.parser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Values of "Label: value" lines, as in Librus tooltips. A line without a known label continues the previous value
 * on a new line; blank lines and lines before the first label are ignored.
 */
public final class LabelledText {

    private LabelledText() {
    }

    public static Map<String, String> values(List<String> lines, List<String> labels) {
        Map<String, String> values = new LinkedHashMap<>();
        Optional<String> currentLabel = Optional.empty();
        for (String line : lines.stream().filter(line -> !line.isBlank()).toList()) {
            Optional<String> label = labels.stream().filter(line::startsWith).findFirst();
            if (label.isPresent()) {
                values.put(label.get(), line.substring(label.get().length()).strip());
                currentLabel = label;
            } else {
                currentLabel.ifPresent(continued -> values.merge(continued, line, (value, next) -> value + "\n" + next));
            }
        }
        return values;
    }
}
