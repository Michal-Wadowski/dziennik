package ddns.wadosm.librus.model.announcement;

import java.util.List;

/**
 * School notice board ("Ogłoszenia"), newest first as on the page.
 */
public record Announcements(List<Announcement> announcements) {
}
