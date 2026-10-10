package ddns.wadosm.librus.parser.message;

import ddns.wadosm.librus.model.message.InboxPage;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.parser.LibrusContentException;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

import static ddns.wadosm.librus.parser.message.MessageFields.decodedText;
import static ddns.wadosm.librus.parser.message.MessageFields.optionalDateTime;
import static ddns.wadosm.librus.parser.message.MessageFields.orEmpty;
import static ddns.wadosm.librus.parser.message.MessageFields.sender;

/**
 * Parses an inbox page of the messages API (JSON). Content there is only a Base64 preview of the message.
 */
@Singleton
@RequiredArgsConstructor
public class InboxParser {

    private final ObjectMapper objectMapper;

    public InboxPage parse(String json, int page) {
        InboxResponse response = read(json);
        if (response.data() == null || response.total() == null) {
            throw new LibrusContentException("Not an inbox response");
        }
        return new InboxPage(page, response.total(), response.data().stream()
                .map(InboxParser::summary)
                .toList());
    }

    private InboxResponse read(String json) {
        try {
            return Optional.ofNullable(objectMapper.readValue(json, InboxResponse.class))
                    .orElseThrow(() -> new LibrusContentException("Empty inbox response"));
        } catch (IOException e) {
            throw new LibrusContentException("Not an inbox response: " + e.getMessage());
        }
    }

    private static MessageSummary summary(InboxResponse.Item item) {
        return new MessageSummary(
                Long.parseLong(item.messageId()),
                sender(item.senderName(), item.senderFirstName(), item.senderLastName()),
                orEmpty(item.topic()),
                decodedText(item.content()),
                LocalDateTime.parse(item.sendDate()),
                optionalDateTime(item.readDate()),
                item.isAnyFileAttached());
    }
}
