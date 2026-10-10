package ddns.wadosm.librus.client;

import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.model.message.InboxPage;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.parser.message.InboxParser;
import ddns.wadosm.librus.parser.message.MessageParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagesClientTest {

    private static final int PAGE_SIZE = 50;

    @Mock
    LibrusConnector connector;

    @Mock
    InboxParser inboxParser;

    @Mock
    MessageParser messageParser;

    private MessagesClient client;

    @BeforeEach
    void setUp() {
        client = new MessagesClient(connector, inboxParser, messageParser);
    }

    @Test
    void fetches_inbox_page() {
        InboxPage page = new InboxPage(2, 60, List.of());
        when(connector.fetchMessages("/api/inbox/messages?page=2&limit=10")).thenReturn("{json}");
        when(inboxParser.parse("{json}", 2)).thenReturn(page);

        assertThat(client.inbox(2, 10)).isSameAs(page);
    }

    @Test
    void collects_all_pages_until_total_reached() {
        stubPage(1, 60, summaries(0, 50));
        stubPage(2, 60, summaries(50, 10));

        assertThat(client.allInbox()).hasSize(60);
        verify(connector, never()).fetchMessages("/api/inbox/messages?page=3&limit=" + PAGE_SIZE);
    }

    @Test
    void stops_on_empty_page_even_if_total_not_reached() {
        stubPage(1, 60, summaries(0, 50));
        stubPage(2, 60, List.of());

        assertThat(client.allInbox()).hasSize(50);
    }

    @Test
    void does_not_open_messages_when_listing_inbox() {
        stubPage(1, 1, summaries(0, 1));

        client.allInbox();

        verify(connector, never()).fetchMessages("/api/inbox/messages/0");
    }

    @Test
    void fetches_message_by_id() {
        Message message = new Message(1000002, "Jan Kowalski", "Nauczyciel", "Temat", "Treść", LocalDateTime.of(2026, 10, 2, 8, 30),
                Optional.empty(), List.of(), Optional.empty(), 1);
        when(connector.fetchMessages("/api/inbox/messages/1000002")).thenReturn("{message}");
        when(messageParser.parse("{message}")).thenReturn(message);

        assertThat(client.message(1000002)).isSameAs(message);
    }

    private void stubPage(int page, int total, List<MessageSummary> messages) {
        String json = "{page " + page + "}";
        when(connector.fetchMessages("/api/inbox/messages?page=" + page + "&limit=" + PAGE_SIZE)).thenReturn(json);
        when(inboxParser.parse(json, page)).thenReturn(new InboxPage(page, total, messages));
    }

    private static List<MessageSummary> summaries(int firstId, int count) {
        return IntStream.range(firstId, firstId + count)
                .mapToObj(id -> new MessageSummary(id, "Nadawca", "Temat", "", LocalDateTime.of(2026, 10, 1, 8, 0), Optional.empty(), false))
                .toList();
    }
}
