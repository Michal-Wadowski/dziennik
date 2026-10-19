package ddns.wadosm.librus.model.schedule;

import java.util.stream.Stream;

public enum EventCategory {

    TEST("Sprawdzian"),
    QUIZ("kartkówka"),
    OTHER_INFORMATION("inne informacje"),
    TRIP("Wycieczka"),
    UNKNOWN("");

    private final String label;

    EventCategory(String label) {
        this.label = label;
    }

    public static EventCategory fromLabel(String label) {
        return Stream.of(values())
                .filter(category -> category.label.equalsIgnoreCase(label))
                .findFirst()
                .orElse(UNKNOWN);
    }
}
