package ddns.wadosm.librus.parser.message;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Conversions shared by the messages API responses: Base64 content, ISO local date-times, sender name.
 */
final class MessageFields {

    private MessageFields() {
    }

    static String decodedText(String base64) {
        return Optional.ofNullable(base64)
                .map(encoded -> new String(Base64.getMimeDecoder().decode(encoded), StandardCharsets.UTF_8))
                .orElse("");
    }

    static Optional<LocalDateTime> optionalDateTime(String text) {
        return Optional.ofNullable(text)
                .filter(value -> !value.isBlank())
                .map(LocalDateTime::parse);
    }

    // senderName is the display name; first and last name are the fallback
    static String sender(String senderName, String firstName, String lastName) {
        return Optional.ofNullable(senderName)
                .filter(name -> !name.isBlank())
                .orElseGet(() -> Stream.of(firstName, lastName)
                        .filter(part -> part != null && !part.isBlank())
                        .collect(Collectors.joining(" ")));
    }

    static String orEmpty(String text) {
        return Optional.ofNullable(text).orElse("");
    }
}
