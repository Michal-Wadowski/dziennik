package ddns.wadosm.store;

import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Kinds of collected data, each kept in its own collection. Items are synced per scope, whose format depends on the kind:
 * a month for the schedule and events, a week for the timetable, the whole set for the rest.
 */
public enum DataKind {

    SCHEDULE("schedule", Scopes.MONTH),
    TIMETABLE("timetable", Scopes.WEEK),
    ANNOUNCEMENTS("announcements", Scopes.WHOLE_SET_PATTERN),
    GRADES("grades", Scopes.WHOLE_SET_PATTERN),
    ATTENDANCE("attendance", Scopes.WHOLE_SET_PATTERN),
    INBOX("inbox", Scopes.WHOLE_SET_PATTERN),
    // Derived from other kinds, not fetched; scoped by the month the event happened
    EVENTS("events", Scopes.MONTH);

    public static final String WHOLE_SET = "all";

    private final String collection;
    private final Pattern scopeFormat;

    DataKind(String collection, Pattern scopeFormat) {
        this.collection = collection;
        this.scopeFormat = scopeFormat;
    }

    public String collection() {
        return collection;
    }

    /**
     * Whether the scope has this kind's format, e.g. "2026-09" for the schedule or "2026-10-05_2026-10-11" for the timetable.
     */
    public boolean hasScope(String scope) {
        return scopeFormat.matcher(scope).matches();
    }

    public static Optional<DataKind> fromCollection(String collection) {
        return Stream.of(values())
                .filter(kind -> kind.collection.equals(collection))
                .findFirst();
    }

    // Enum constants cannot refer to static fields of their own enum in constructor arguments
    private static final class Scopes {
        private static final Pattern MONTH = Pattern.compile("\\d{4}-\\d{2}");
        private static final Pattern WEEK = Pattern.compile("\\d{4}-\\d{2}-\\d{2}_\\d{4}-\\d{2}-\\d{2}");
        private static final Pattern WHOLE_SET_PATTERN = Pattern.compile(Pattern.quote(WHOLE_SET));
    }
}
