package ddns.wadosm.librus.parser.message;

import ddns.wadosm.librus.model.message.Attachment;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.parser.LibrusContentException;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static ddns.wadosm.librus.parser.message.MessageFields.decodedText;
import static ddns.wadosm.librus.parser.message.MessageFields.optionalDateTime;
import static ddns.wadosm.librus.parser.message.MessageFields.orEmpty;
import static ddns.wadosm.librus.parser.message.MessageFields.sender;

/**
 * Parses one message of the messages API (JSON); its "Message" field is the full content in Base64.
 */
@Singleton
@RequiredArgsConstructor
public class MessageParser {

    private final ObjectMapper objectMapper;

    public Message parse(String json) {
        MessageResponse.Data data = Optional.ofNullable(read(json).data())
                .orElseThrow(() -> new LibrusContentException("Not a message response"));
        return new Message(
                Long.parseLong(data.messageId()),
                sender(data.senderName(), data.senderFirstName(), data.senderLastName()),
                orEmpty(data.senderGroup()),
                orEmpty(data.topic()),
                decodedText(data.message()),
                LocalDateTime.parse(data.sendDate()),
                optionalDateTime(data.readDate()),
                Optional.ofNullable(data.attachments()).orElseGet(List::of).stream()
                        .map(attachment -> new Attachment(attachment.id(), attachment.filename()))
                        .toList(),
                Optional.ofNullable(data.attachementInfo()).filter(info -> !info.isBlank()),
                data.receiversCount());
    }

    private MessageResponse read(String json) {
        try {
            return Optional.ofNullable(objectMapper.readValue(json, MessageResponse.class))
                    .orElseThrow(() -> new LibrusContentException("Empty message response"));
        } catch (IOException e) {
            throw new LibrusContentException("Not a message response: " + e.getMessage());
        }
    }
}
