package ddns.wadosm.librus.parser.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * Response of GET /api/inbox/messages, only the fields used.
 */
@Serdeable
@JsonIgnoreProperties(ignoreUnknown = true)
record InboxResponse(@Nullable List<Item> data, @Nullable Integer total) {

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Item(
            String messageId,
            @Nullable String senderFirstName,
            @Nullable String senderLastName,
            @Nullable String senderName,
            @Nullable String topic,
            @Nullable String content,
            String sendDate,
            @Nullable String readDate,
            boolean isAnyFileAttached) {
    }
}
