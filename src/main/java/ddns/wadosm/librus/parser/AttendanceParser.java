package ddns.wadosm.librus.parser;

import ddns.wadosm.librus.model.Attendance;
import jakarta.inject.Singleton;

@Singleton
public class AttendanceParser implements HtmlParser<Attendance> {

    // Placeholder until sample pages are available
    @Override
    public Attendance parse(String html) {
        return new Attendance();
    }
}
