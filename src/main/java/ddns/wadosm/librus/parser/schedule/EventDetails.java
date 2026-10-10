package ddns.wadosm.librus.parser.schedule;

import ddns.wadosm.librus.parser.LabelledText;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tooltip of a lesson event or parent meeting: "Nauczyciel: ...", "Opis: ..." (possibly several lines), "Data dodania: ...".
 */
record EventDetails(String teacher, String description, LocalDateTime addedAt) {

    private static final String TEACHER = "Nauczyciel:";
    private static final String DESCRIPTION = "Opis:";
    private static final String ADDED_AT = "Data dodania:";
    private static final List<String> LABELS = List.of(TEACHER, DESCRIPTION, ADDED_AT);
    private static final DateTimeFormatter ADDED_AT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static Optional<EventDetails> from(List<String> lines) {
        Map<String, String> values = LabelledText.values(lines, LABELS);
        return Optional.of(values)
                .filter(found -> found.keySet().containsAll(LABELS))
                .map(found -> new EventDetails(
                        found.get(TEACHER),
                        found.get(DESCRIPTION),
                        LocalDateTime.parse(found.get(ADDED_AT), ADDED_AT_FORMAT)));
    }
}
