package ddns.wadosm.librus.client;

import ddns.wadosm.librus.model.message.InboxPage;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.session.SessionStore;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Reads the live inbox with the stored session. Opens only messages that are already read, so nothing gets marked as read.
 * Logs only counts - messages are personal data.
 */
@Slf4j
@Tag("live")
@MicronautTest
class MessagesClientLiveTest {

    private static final int FIRST_PAGE = 1;
    private static final int SMALL_PAGE = 10;

    @Inject
    SessionStore sessionStore;

    @Inject
    MessagesClient client;

    @BeforeEach
    void requireStoredSession() {
        assumeTrue(sessionStore.load().isPresent(), "No stored session - run LibrusLoginLiveTest first");
    }

    @Test
    void lists_whole_inbox() {
        InboxPage firstPage = client.inbox(FIRST_PAGE, SMALL_PAGE);

        List<MessageSummary> all = client.allInbox();

        assertThat(all).hasSize(firstPage.total());
        log.info("Inbox: {} messages, {} unread, {} with attachments", all.size(),
                all.stream().filter(MessageSummary::unread).count(),
                all.stream().filter(MessageSummary::hasAttachments).count());
    }

    @Test
    void opens_already_read_message_with_attachments() {
        MessageSummary summary = client.allInbox().stream()
                .filter(message -> !message.unread() && message.hasAttachments())
                .findFirst()
                .orElseThrow(() -> new AssertionError("No read message with attachments in inbox"));

        Message message = client.message(summary.id());

        assertThat(message.id()).isEqualTo(summary.id());
        assertThat(message.content()).startsWith(summary.preview().strip().substring(0, Math.min(summary.preview().strip().length(), SMALL_PAGE)));
        assertThat(message.attachments()).isNotEmpty();
        log.info("Message: {} characters, {} attachments, preview {} characters", message.content().length(),
                message.attachments().size(), summary.preview().length());
    }
}
