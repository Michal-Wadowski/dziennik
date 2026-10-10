package ddns.wadosm.librus.model.grade;

import java.util.List;

/**
 * Current grades ("Oceny bieżące") per subject, in page order.
 */
public record Grades(List<SubjectGrades> subjects) {
}
