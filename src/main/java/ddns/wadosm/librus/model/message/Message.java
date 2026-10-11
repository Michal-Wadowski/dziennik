package ddns.wadosm.librus.model.message;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * @param senderGroup    role of the sender, e.g. "Nauczyciel"
 * @param content        full plain text, line breaks kept
 * @param attachmentInfo note shown with attachments, e.g. how long they are kept
 * @param receiversCount number of people the message was sent to
 */
@Serdeable
public record Message(
        long id,
        String sender,
        String senderGroup,
        String topic,
        String content,
        LocalDateTime sentAt,
        Optional<LocalDateTime> readAt,
        List<Attachment> attachments,
        Optional<String> attachmentInfo,
        int receiversCount) {
}
