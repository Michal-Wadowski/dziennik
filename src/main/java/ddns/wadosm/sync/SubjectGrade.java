package ddns.wadosm.sync;

import ddns.wadosm.librus.model.grade.Grade;
import io.micronaut.serde.annotation.Serdeable;

/**
 * A grade stored together with its subject, which the grade itself does not carry.
 */
@Serdeable
public record SubjectGrade(String subject, Grade grade) {
}
