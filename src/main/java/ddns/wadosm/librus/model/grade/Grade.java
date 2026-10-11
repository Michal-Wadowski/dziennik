package ddns.wadosm.librus.model.grade;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;
import java.util.Optional;

/**
 * @param id          Librus id of the grade details page; formative grades are numbered separately
 * @param period      school year period (1 or 2)
 * @param value       as shown, e.g. "5+", "np", "+"
 * @param description meaning given by the teacher, e.g. "nieprzygotowany" or "85%"
 * @param corrects    grade this one corrects, e.g. "1 (Kartkówka)"
 * @param formative   formative assessment ("ocena kształtująca"), not counted like regular grades
 */
@Serdeable
public record Grade(
        long id,
        int period,
        String value,
        Optional<String> description,
        String category,
        LocalDate date,
        String teacher,
        String addedBy,
        Optional<String> comment,
        Optional<String> corrects,
        boolean formative) {
}
