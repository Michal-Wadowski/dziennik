package ddns.wadosm.librus.parser.message;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.message.InboxPage;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.parser.LibrusContentException;
import io.micronaut.serde.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Uses synthetic JSON in the shape of the real inbox API - real messages cannot be reliably anonymised.
 */
@Slf4j
class InboxParserTest {

    private static final int FIRST_PAGE = 1;

    private final InboxParser parser = new InboxParser(ObjectMapper.getDefault());
    private final InboxPage inbox = parser.parse(RawResponses.read("wiadomosci/inbox-page-1.json"), FIRST_PAGE);

    @Test
    void logs_all_entries() {
        log.info("Inbox page {} of {} messages:\n{}", inbox.page(), inbox.total(), inbox.messages().stream()
                .map(MessageSummary::toString)
                .collect(Collectors.joining("\n")));

        assertThat(inbox.messages()).isNotEmpty();
    }

    @Test
    void reads_page_and_total() {
        assertThat(inbox.page()).isEqualTo(FIRST_PAGE);
        assertThat(inbox.total()).isEqualTo(3);
    }

    @Test
    void decodes_message_summary() {
        assertThat(inbox.messages().get(1)).isEqualTo(new MessageSummary(1000002, "Jan Kowalski", "Zgoda na udział w zajęciach",
                "Dzień dobry, w załączeniu przesyłam formularz zgody.", LocalDateTime.of(2026, 10, 2, 8, 30),
                Optional.of(LocalDateTime.of(2026, 10, 2, 19, 11, 45)), true));
    }

    @Test
    void has_no_read_date_for_unread_message() {
        assertThat(inbox.messages().getFirst()).satisfies(message -> {
            assertThat(message.readAt()).isEmpty();
            assertThat(message.unread()).isTrue();
        });
    }

    @Test
    void parses_empty_page() {
        assertThat(parser.parse("{\"data\":[],\"total\":3}", 2).messages()).isEmpty();
    }

    @Test
    void fails_on_unexpected_response() {
        assertThatThrownBy(() -> parser.parse("<html>Brak dostępu</html>", FIRST_PAGE))
                .isInstanceOf(LibrusContentException.class);
    }
}
