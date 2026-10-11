package ddns.wadosm.librus.model.message;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Inbox list entry. Listing does not open the message, so it does not mark it as read.
 *
 * @param preview beginning of the content, as shown in the inbox list
 * @param readAt  missing for unread messages
 */
@Serdeable
public record MessageSummary(
        long id,
        String sender,
        String topic,
        String preview,
        LocalDateTime sentAt,
        Optional<LocalDateTime> readAt,
        boolean hasAttachments) {

    public boolean unread() {
        return readAt.isEmpty();
    }
}
