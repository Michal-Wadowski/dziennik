package ddns.wadosm.librus.parser;

import ddns.wadosm.librus.model.Grades;
import jakarta.inject.Singleton;

@Singleton
public class GradesParser implements HtmlParser<Grades> {

    // Placeholder until sample pages are available
    @Override
    public Grades parse(String html) {
        return new Grades();
    }
}
