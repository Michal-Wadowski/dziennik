package ddns.wadosm.librus.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

class LabelledTextTest {

    private static final List<String> LABELS = List.of("Nauczyciel:", "Opis:", "Dodał:");

    @Test
    void reads_value_of_each_label() {
        assertThat(LabelledText.values(List.of("Nauczyciel: Nowak Anna", "Dodał: Nowak Anna"), LABELS))
                .containsExactly(entry("Nauczyciel:", "Nowak Anna"), entry("Dodał:", "Nowak Anna"));
    }

    @Test
    void continues_value_with_unlabelled_lines() {
        assertThat(LabelledText.values(List.of("Opis: first", "second", "Dodał: X"), LABELS))
                .containsEntry("Opis:", "first\nsecond");
    }

    @Test
    void ignores_blank_lines_and_lines_before_first_label() {
        assertThat(LabelledText.values(List.of("intro", "Dodał: X", "", " "), LABELS))
                .containsExactly(entry("Dodał:", "X"));
    }
}
