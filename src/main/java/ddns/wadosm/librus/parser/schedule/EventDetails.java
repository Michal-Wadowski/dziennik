package ddns.wadosm.librus.parser.schedule;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Tooltip of a lesson event or parent meeting: "Nauczyciel: ...", "Opis: ..." (possibly several lines), "Data dodania: ...".
 */
record EventDetails(String teacher, String description, LocalDateTime addedAt) {

    private static final String TEACHER = "Nauczyciel:";
    private static final String DESCRIPTION = "Opis:";
    private static final String ADDED_AT = "Data dodania:";
    private static final DateTimeFormatter ADDED_AT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int NOT_FOUND = -1;

    static Optional<EventDetails> from(List<String> lines) {
        int descriptionIndex = indexOf(lines, DESCRIPTION);
        int addedAtIndex = indexOf(lines, ADDED_AT);
        if (descriptionIndex == NOT_FOUND || addedAtIndex < descriptionIndex) {
            return Optional.empty();
        }
        String description = lines.subList(descriptionIndex, addedAtIndex).stream()
                .collect(Collectors.joining("\n"))
                .substring(DESCRIPTION.length())
                .strip();
        return value(lines, TEACHER).map(teacher -> new EventDetails(
                teacher,
                description,
                LocalDateTime.parse(lines.get(addedAtIndex).substring(ADDED_AT.length()).strip(), ADDED_AT_FORMAT)));
    }

    private static int indexOf(List<String> lines, String label) {
        return lines.stream()
                .filter(line -> line.startsWith(label))
                .findFirst()
                .map(lines::indexOf)
                .orElse(NOT_FOUND);
    }

    private static Optional<String> value(List<String> lines, String label) {
        return lines.stream()
                .filter(line -> line.startsWith(label))
                .map(line -> line.substring(label.length()).strip())
                .findFirst();
    }
}
