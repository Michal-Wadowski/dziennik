package ddns.wadosm.librus.client;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.SequencedMap;

/**
 * Month selection form of the schedule page. The request key is the page's CSRF token.
 */
public record ScheduleForm(String requestKey, YearMonth month) {

    public SequencedMap<String, String> fields() {
        SequencedMap<String, String> fields = new LinkedHashMap<>();
        fields.put("requestkey", requestKey);
        fields.put("miesiac", String.valueOf(month.getMonthValue()));
        fields.put("rok", String.valueOf(month.getYear()));
        return fields;
    }
}
