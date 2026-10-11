package ddns.wadosm.librus.model.grade;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;
import java.util.Optional;

/**
 * @param firstPeriodGrade  mid-year grade ("I"), missing until given
 * @param secondPeriodGrade second period grade ("II"), missing until given
 * @param finalGrade        end of year grade ("R"), missing until given
 */
@Serdeable
public record SubjectGrades(
        String subject,
        List<Grade> grades,
        Optional<String> firstPeriodGrade,
        Optional<String> secondPeriodGrade,
        Optional<String> finalGrade) {
}
