package ddns.wadosm.librus.parser.message;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class MessageFieldsTest {

    @Test
    void decodes_base64_text() {
        assertThat(MessageFields.decodedText(base64("Zeszyty do języka polskiego".getBytes(StandardCharsets.UTF_8))))
                .isEqualTo("Zeszyty do języka polskiego");
    }

    @Test
    void drops_character_cut_in_half_at_end_of_preview() {
        byte[] full = "zeszytów do języka".getBytes(StandardCharsets.UTF_8);
        // Librus cuts previews by bytes: here inside the two-byte "ę"
        byte[] cut = Arrays.copyOf(full, "zeszytów do j".getBytes(StandardCharsets.UTF_8).length + 1);

        assertThat(MessageFields.decodedText(base64(cut))).isEqualTo("zeszytów do j");
    }

    @Test
    void decodes_missing_text_as_empty() {
        assertThat(MessageFields.decodedText(null)).isEmpty();
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}
