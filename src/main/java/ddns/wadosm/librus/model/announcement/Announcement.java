package ddns.wadosm.librus.model.announcement;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

/**
 * @param content plain text; line breaks and blank lines of the original are kept as {@code \n}
 */
@Serdeable
public record Announcement(String title, String author, LocalDate publishedOn, String content) {
}
