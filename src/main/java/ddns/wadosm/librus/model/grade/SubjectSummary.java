package ddns.wadosm.librus.model.grade;

import io.micronaut.serde.annotation.Serdeable;

import java.util.Optional;

/**
 * Period and final grades of a subject; its individual grades are stored as separate items.
 */
@Serdeable
public record SubjectSummary(String subject, Optional<String> firstPeriodGrade, Optional<String> secondPeriodGrade,
                             Optional<String> finalGrade) {
}
