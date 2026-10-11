package ddns.wadosm.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Matches people by name regardless of word order and case: Librus writes "Kamiński Piotr" in the timetable but
 * "Piotr Kamiński" in cancelled lessons, announcements and messages.
 */
final class TeacherNames {

    private static final String WORD_SEPARATOR = "\\s+";

    private final Set<String> normalized;

    TeacherNames(Collection<String> names) {
        this.normalized = names.stream().map(TeacherNames::normalize).collect(Collectors.toSet());
    }

    boolean contains(String name) {
        return normalized.contains(normalize(name));
    }

    private static String normalize(String name) {
        return Arrays.stream(name.strip().toLowerCase(Locale.ROOT).split(WORD_SEPARATOR))
                .sorted()
                .collect(Collectors.joining(" "));
    }
}
