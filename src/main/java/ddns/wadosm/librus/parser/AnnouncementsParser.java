package ddns.wadosm.librus.parser;

import ddns.wadosm.librus.model.Announcements;
import jakarta.inject.Singleton;

@Singleton
public class AnnouncementsParser implements HtmlParser<Announcements> {

    // Placeholder until sample pages are available
    @Override
    public Announcements parse(String html) {
        return new Announcements();
    }
}
