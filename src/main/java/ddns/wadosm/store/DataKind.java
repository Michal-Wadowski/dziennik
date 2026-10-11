package ddns.wadosm.store;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Kinds of collected data, each kept in its own collection.
 */
public enum DataKind {

    SCHEDULE("schedule"),
    TIMETABLE("timetable"),
    ANNOUNCEMENTS("announcements"),
    GRADES("grades"),
    ATTENDANCE("attendance"),
    INBOX("inbox");

    private final String collection;

    DataKind(String collection) {
        this.collection = collection;
    }

    public String collection() {
        return collection;
    }

    public static Optional<DataKind> fromCollection(String collection) {
        return Stream.of(values())
                .filter(kind -> kind.collection.equals(collection))
                .findFirst();
    }
}
