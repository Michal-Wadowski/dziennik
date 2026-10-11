package ddns.wadosm.api;

import ddns.wadosm.librus.model.message.Message;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Full message as served by the API.
 *
 * @param attachmentInfo note shown with attachments, e.g. how long they are kept
 */
@Serdeable
public record MessageDto(long id, String sender, String senderGroup, String topic, String content, LocalDateTime sentAt,
                         @Nullable LocalDateTime readAt, List<AttachmentDto> attachments, @Nullable String attachmentInfo,
                         int receiversCount) {

    static MessageDto from(Message message) {
        return new MessageDto(message.id(), message.sender(), message.senderGroup(), message.topic(), message.content(),
                message.sentAt(), message.readAt().orElse(null),
                message.attachments().stream().map(attachment -> new AttachmentDto(attachment.id(), attachment.filename())).toList(),
                message.attachmentInfo().orElse(null), message.receiversCount());
    }

    @Serdeable
    public record AttachmentDto(String id, String filename) {
    }
}
