package ddns.wadosm.librus.client;

import ddns.wadosm.librus.model.timetable.TimetableWeek;

import java.util.LinkedHashMap;
import java.util.SequencedMap;

/**
 * Week selection form of the timetable page. The request key is the page's CSRF token; extra-curricular lessons
 * ("zsk", "ni") are shown as in the browser.
 */
public record TimetableForm(String requestKey, TimetableWeek week) {

    private static final String CHECKED = "on";

    public SequencedMap<String, String> fields() {
        SequencedMap<String, String> fields = new LinkedHashMap<>();
        fields.put("requestkey", requestKey);
        fields.put("tydzien", week.formValue());
        fields.put("pokaz_zajecia_zsk", CHECKED);
        fields.put("pokaz_zajecia_ni", CHECKED);
        return fields;
    }
}
