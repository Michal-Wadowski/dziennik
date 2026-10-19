package ddns.wadosm.sync;

import ddns.wadosm.librus.client.MessagesClient;
import ddns.wadosm.librus.client.SynergiaClient;
import ddns.wadosm.librus.model.schedule.ScheduleEntry;
import ddns.wadosm.librus.model.timetable.TimetableWeek;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.SyncItem;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ddns.wadosm.store.DataKind.WHOLE_SET;

/**
 * Fetches every kind of data and synchronizes it with the store, then derives the timeline events from it. Kinds are independent, so one failing does not stop
 * the others. The inbox is only listed - messages are never opened, so nothing gets marked as read.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class SyncService {

    private static final int MONTHS_AHEAD = 1;
    private static final int WEEKS_AHEAD = 1;

    private final SynergiaClient synergia;
    private final MessagesClient messages;
    private final SyncItems items;
    private final Synchronizer synchronizer;
    private final TimelineEvents timelineEvents;
    private final TeacherSubjects teacherSubjects;
    private final Clock clock;

    public SyncOutcome syncAll() {
        List<Attempt> attempts = Stream.of(
                        // Subjects missing in the schedule are guessed from the timetable, so it runs first
                        task(DataKind.TIMETABLE, this::timetable),
                        task(DataKind.SCHEDULE, this::schedule),
                        task(DataKind.ANNOUNCEMENTS, this::announcements),
                        task(DataKind.GRADES, this::grades),
                        task(DataKind.ATTENDANCE, this::attendance),
                        task(DataKind.INBOX, this::inbox),
                        // Derived from the kinds above, so it runs after them
                        task(DataKind.EVENTS, this::events))
                .map(this::run)
                .toList();
        SyncOutcome outcome = new SyncOutcome(
                attempts.stream().flatMap(attempt -> attempt.result().stream()).toList(),
                attempts.stream().flatMap(attempt -> attempt.failure().stream()).toList());
        log.info("Sync finished: {}", outcome.results());
        return outcome;
    }

    private Fetched schedule() {
        YearMonth thisMonth = YearMonth.now(clock);
        List<YearMonth> months = Stream.iterate(thisMonth, month -> month.plusMonths(1)).limit(MONTHS_AHEAD + 1).toList();
        UnaryOperator<ScheduleEntry> subjectGuesser = teacherSubjects.subjectGuesser();
        return new Fetched(
                months.stream().map(YearMonth::toString).collect(Collectors.toSet()),
                months.stream()
                        .flatMap(month -> synergia.schedule(month).entries().stream()
                                .map(entry -> items.scheduleEntry(subjectGuesser.apply(entry), month.toString())))
                        .toList());
    }

    private Fetched timetable() {
        TimetableWeek thisWeek = TimetableWeek.containing(LocalDate.now(clock));
        List<TimetableWeek> weeks = Stream.iterate(thisWeek, TimetableWeek::next).limit(WEEKS_AHEAD + 1).toList();
        return new Fetched(
                weeks.stream().map(TimetableWeek::formValue).collect(Collectors.toSet()),
                weeks.stream()
                        .flatMap(week -> synergia.timetable(week).lessons().stream()
                                .map(lesson -> items.timetableLesson(lesson, week.formValue())))
                        .toList());
    }

    private Fetched announcements() {
        return wholeSet(synergia.announcements().announcements().stream().map(items::announcement));
    }

    private Fetched grades() {
        return wholeSet(synergia.grades().subjects().stream().flatMap(items::subjectGrades));
    }

    private Fetched attendance() {
        return wholeSet(synergia.attendance().entries().stream().map(items::attendance));
    }

    private Fetched inbox() {
        return wholeSet(messages.allInbox().stream().map(items::message));
    }

    private Fetched events() {
        TimelineEvents.Derived derived = timelineEvents.derive();
        return new Fetched(derived.scopes(), derived.items());
    }

    private static Fetched wholeSet(Stream<SyncItem> fetched) {
        return new Fetched(Set.of(WHOLE_SET), fetched.toList());
    }

    private Attempt run(Task task) {
        try {
            Fetched fetched = task.fetch().get();
            return new Attempt(Optional.of(synchronizer.sync(task.kind(), fetched.scopes(), fetched.items())), Optional.empty());
        } catch (RuntimeException e) {
            log.error("Sync of {} failed", task.kind(), e);
            return new Attempt(Optional.empty(), Optional.of(new SyncFailure(task.kind(), e)));
        }
    }

    private static Task task(DataKind kind, Supplier<Fetched> fetch) {
        return new Task(kind, fetch);
    }

    private record Task(DataKind kind, Supplier<Fetched> fetch) {
    }

    private record Attempt(Optional<SyncResult> result, Optional<SyncFailure> failure) {
    }

    private record Fetched(Set<String> scopes, List<SyncItem> items) {
    }
}
