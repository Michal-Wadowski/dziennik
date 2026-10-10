package ddns.wadosm.librus.parser.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * Response of GET /api/inbox/messages/{id}, only the fields used. Field names follow the API, including its spelling.
 */
@Serdeable
@JsonIgnoreProperties(ignoreUnknown = true)
record MessageResponse(@Nullable Data data) {

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Data(
            String messageId,
            @Nullable String senderFirstName,
            @Nullable String senderLastName,
            @Nullable String senderName,
            @Nullable String senderGroup,
            @Nullable String topic,
            @JsonProperty("Message") @Nullable String message,
            String sendDate,
            @Nullable String readDate,
            @Nullable String attachementInfo,
            @Nullable List<AttachmentItem> attachments,
            int receiversCount) {
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record AttachmentItem(String id, String filename) {
    }
}
