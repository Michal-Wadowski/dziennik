package ddns.wadosm.librus.parser.grade;

import ddns.wadosm.librus.model.grade.Grade;
import ddns.wadosm.librus.model.grade.Grades;
import ddns.wadosm.librus.model.grade.SubjectGrades;
import ddns.wadosm.librus.parser.HtmlParser;
import ddns.wadosm.librus.parser.HtmlText;
import ddns.wadosm.librus.parser.LabelledText;
import ddns.wadosm.librus.parser.LibrusContentException;
import ddns.wadosm.librus.parser.LibrusDates;
import jakarta.inject.Singleton;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Parses the current grades table ("Oceny bieżące") of the grades page. Each subject row has grade cells per period;
 * every grade is a link whose tooltip holds its details. Point grades ("Oceny punktowe") are not parsed yet.
 */
@Singleton
public class GradesParser implements HtmlParser<Grades> {

    private static final String CURRENT_GRADES_TABLE = "h3:containsOwn(Oceny bieżące) ~ table.decorated";
    private static final String GRADE_LINK = "a.ocena";
    private static final String FORMATIVE_PATH_FRAGMENT = "/ksztaltujace/";
    private static final Pattern TRAILING_ID = Pattern.compile("(\\d+)$");
    private static final String NO_GRADE = "-";
    private static final int FIRST_PERIOD = 1;
    private static final int SECOND_PERIOD = 2;
    private static final int SUBJECT_ROW_CELLS = 10;
    private static final int SUBJECT_CELL = 1;
    private static final int FIRST_PERIOD_GRADES_CELL = 2;
    private static final int FIRST_PERIOD_GRADE_CELL = 4;
    private static final int SECOND_PERIOD_GRADES_CELL = 5;
    private static final int SECOND_PERIOD_GRADE_CELL = 7;
    private static final int FINAL_GRADE_CELL = 9;

    private static final String DESCRIPTION = "Ocena:";
    private static final String CATEGORY = "Kategoria:";
    private static final String DATE = "Data:";
    private static final String TEACHER = "Nauczyciel:";
    private static final String ADDED_BY = "Dodał:";
    private static final String COMMENT = "Komentarz:";
    private static final String CORRECTS = "Poprawa oceny:";
    private static final List<String> TOOLTIP_LABELS = List.of(DESCRIPTION, CATEGORY, DATE, TEACHER, ADDED_BY, COMMENT, CORRECTS);

    @Override
    public Grades parse(String html) {
        Element table = Optional.ofNullable(Jsoup.parse(html).selectFirst(CURRENT_GRADES_TABLE))
                .orElseThrow(() -> new LibrusContentException("No current grades table in page"));
        return new Grades(subjectRows(table)
                .map(GradesParser::subjectGrades)
                .toList());
    }

    // Subject rows are followed by hidden rows with nested detail tables, which are skipped
    private static Stream<Element> subjectRows(Element table) {
        return table.select("tr").stream()
                .filter(row -> row.closest("table") == table)
                .filter(row -> row.children().size() >= SUBJECT_ROW_CELLS);
    }

    private static SubjectGrades subjectGrades(Element row) {
        Elements cells = row.children();
        return new SubjectGrades(
                HtmlText.normalize(cells.get(SUBJECT_CELL).text()),
                Stream.concat(
                                grades(cells.get(FIRST_PERIOD_GRADES_CELL), FIRST_PERIOD),
                                grades(cells.get(SECOND_PERIOD_GRADES_CELL), SECOND_PERIOD))
                        .toList(),
                periodGrade(cells.get(FIRST_PERIOD_GRADE_CELL)),
                periodGrade(cells.get(SECOND_PERIOD_GRADE_CELL)),
                periodGrade(cells.get(FINAL_GRADE_CELL)));
    }

    private static Stream<Grade> grades(Element cell, int period) {
        return cell.select(GRADE_LINK).stream()
                .map(link -> grade(link, period));
    }

    private static Grade grade(Element link, int period) {
        String href = link.attr("href");
        long id = id(href);
        Map<String, String> tooltip = LabelledText.values(HtmlText.lines(link.attr("title")), TOOLTIP_LABELS);
        return new Grade(
                id,
                period,
                HtmlText.normalize(link.text()),
                Optional.ofNullable(tooltip.get(DESCRIPTION)),
                required(tooltip, CATEGORY, id),
                LibrusDates.leadingDate(required(tooltip, DATE, id)),
                required(tooltip, TEACHER, id),
                required(tooltip, ADDED_BY, id),
                Optional.ofNullable(tooltip.get(COMMENT)),
                Optional.ofNullable(tooltip.get(CORRECTS)),
                href.contains(FORMATIVE_PATH_FRAGMENT));
    }

    private static long id(String href) {
        Matcher matcher = TRAILING_ID.matcher(href);
        if (!matcher.find()) {
            throw new LibrusContentException("No grade id in " + href);
        }
        return Long.parseLong(matcher.group(1));
    }

    private static String required(Map<String, String> tooltip, String label, long id) {
        return Optional.ofNullable(tooltip.get(label))
                .orElseThrow(() -> new LibrusContentException("Grade " + id + " has no " + label));
    }

    private static Optional<String> periodGrade(Element cell) {
        return Optional.of(HtmlText.normalize(cell.text()))
                .filter(grade -> !grade.isEmpty() && !grade.equals(NO_GRADE));
    }
}
