package ddns.wadosm.librus.model.message;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record Attachment(String id, String filename) {
}
