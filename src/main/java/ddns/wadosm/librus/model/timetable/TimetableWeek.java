package ddns.wadosm.librus.model.timetable;

import io.micronaut.serde.annotation.Serdeable;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Monday to Sunday week, as selectable on the timetable page ("2026-10-12_2026-10-18").
 */
@Serdeable
public record TimetableWeek(LocalDate from, LocalDate to) {

    private static final String FORM_SEPARATOR = "_";
    private static final int DAYS_TO_SUNDAY = 6;
    private static final int DAYS_IN_WEEK = 7;

    public static TimetableWeek containing(LocalDate day) {
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new TimetableWeek(monday, monday.plusDays(DAYS_TO_SUNDAY));
    }

    public static TimetableWeek fromFormValue(String value) {
        String[] days = value.strip().split(FORM_SEPARATOR);
        return new TimetableWeek(LocalDate.parse(days[0]), LocalDate.parse(days[1]));
    }

    public String formValue() {
        return from + FORM_SEPARATOR + to;
    }

    public boolean contains(LocalDate day) {
        return !day.isBefore(from) && !day.isAfter(to);
    }

    public TimetableWeek next() {
        return new TimetableWeek(from.plusDays(DAYS_IN_WEEK), to.plusDays(DAYS_IN_WEEK));
    }
}
