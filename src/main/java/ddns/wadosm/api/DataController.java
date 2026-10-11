package ddns.wadosm.api;

import ddns.wadosm.service.DataService;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.StoredItem;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.exceptions.HttpStatusException;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Serves all collected data for now; filtering will narrow it down.
 */
@Controller("/api")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class DataController {

    static final String DEFAULT_CHANGES_PERIOD = "7d";
    private static final Set<DataKind> COMMUNICATION = EnumSet.of(DataKind.INBOX, DataKind.ANNOUNCEMENTS);

    private final DataService service;
    private final DataDtos dtos;

    /**
     * @param scope optional, repeatable: a month (2026-09) limits the schedule, a week (2026-10-05_2026-10-11) the
     *              timetable; kinds without a scope of their format are complete
     */
    @Get("/data{?scope}")
    public Map<DataKind, List<ItemDto>> all(@Nullable @QueryValue Set<String> scope) {
        return dtos(service.allKinds(scopes(scope)));
    }

    /**
     * All kinds, only items of teachers who teach the student (as in the timetable).
     *
     * @param allCommunication when true, inbox and announcements are returned in full, also from other staff
     * @param scope            as for {@link #all(Set)}
     */
    @Get("/data/teaching{?allCommunication,scope}")
    public Map<DataKind, List<ItemDto>> teaching(@QueryValue(defaultValue = "false") boolean allCommunication,
                                                 @Nullable @QueryValue Set<String> scope) {
        return dtos(service.allKindsOfTeachingStaff(allCommunication ? COMMUNICATION : Set.of(), scopes(scope)));
    }

    /**
     * @param kind  data kind, e.g. SCHEDULE
     * @param scope as for {@link #all(Set)}; ignored unless it has this kind's format
     */
    @Get("/data/{kind}{?scope}")
    public List<ItemDto> ofKind(@PathVariable DataKind kind, @Nullable @QueryValue Set<String> scope) {
        return service.items(kind, scopes(scope)).stream()
                .map(dtos::item)
                .toList();
    }

    /**
     * Events derived from grades and attendance, newest first.
     *
     * @param scope optional, repeatable month, e.g. 2026-09
     */
    @Get("/timeline{?scope}")
    public List<ItemDto> timeline(@Nullable @QueryValue Set<String> scope) {
        return service.timeline(scopes(scope)).stream()
                .map(dtos::item)
                .toList();
    }

    /**
     * @param since how far back to look, e.g. 12h, 7d or PT36H
     */
    @Get("/changes{?since}")
    public List<ChangeDto> changes(@QueryValue(defaultValue = DEFAULT_CHANGES_PERIOD) Duration since) {
        return service.changes(since).stream()
                .map(dtos::change)
                .toList();
    }

    private static Set<String> scopes(Set<String> requested) {
        Set<String> scopes = Optional.ofNullable(requested).orElseGet(Set::of);
        scopes.stream()
                .filter(scope -> !DataService.isKnownScope(scope))
                .findFirst()
                .ifPresent(scope -> {
                    throw new HttpStatusException(HttpStatus.BAD_REQUEST,
                            "Unknown scope " + scope + ", expected e.g. 2026-09, 2026-10-05_2026-10-11 or " + DataKind.WHOLE_SET);
                });
        return scopes;
    }

    private Map<DataKind, List<ItemDto>> dtos(Map<DataKind, List<StoredItem>> items) {
        Map<DataKind, List<ItemDto>> dtos = new EnumMap<>(DataKind.class);
        items.forEach((kind, kindItems) -> dtos.put(kind, kindItems.stream().map(this.dtos::item).toList()));
        return dtos;
    }
}
