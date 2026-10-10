package ddns.wadosm.librus.parser.message;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.message.Attachment;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.parser.LibrusContentException;
import io.micronaut.serde.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Uses synthetic JSON in the shape of the real message API - real messages cannot be reliably anonymised.
 */
@Slf4j
class MessageParserTest {

    private final MessageParser parser = new MessageParser(ObjectMapper.getDefault());
    private final Message message = parser.parse(RawResponses.read("wiadomosci/message-1000002.json"));

    @Test
    void logs_all_entries() {
        log.info("Message:\n{}", message);

        assertThat(message.content()).isNotEmpty();
    }

    @Test
    void decodes_full_content_keeping_line_breaks() {
        assertThat(message.content()).isEqualTo("""
                Dzień dobry,

                w załączeniu przesyłam formularz zgody na udział w zajęciach dodatkowych.
                Proszę o odesłanie do 9 października.

                Pozdrawiam
                Jan Kowalski""");
    }

    @Test
    void reads_message_details() {
        assertThat(message.id()).isEqualTo(1000002);
        assertThat(message.sender()).isEqualTo("Jan Kowalski");
        assertThat(message.senderGroup()).isEqualTo("Nauczyciel");
        assertThat(message.topic()).isEqualTo("Zgoda na udział w zajęciach");
        assertThat(message.sentAt()).isEqualTo(LocalDateTime.of(2026, 10, 2, 8, 30));
        assertThat(message.readAt()).contains(LocalDateTime.of(2026, 10, 2, 19, 11, 45));
        assertThat(message.receiversCount()).isEqualTo(25);
    }

    @Test
    void reads_attachments() {
        assertThat(message.attachments()).containsExactly(
                new Attachment("50000001", "zgoda na zajęcia (1).pdf"),
                new Attachment("50000002", "regulamin.docx"));
        assertThat(message.attachmentInfo()).contains("Załączniki zostaną usunięte po 30 dniach.");
    }

    @Test
    void fails_on_unexpected_response() {
        assertThatThrownBy(() -> parser.parse("{}"))
                .isInstanceOf(LibrusContentException.class);
    }
}
