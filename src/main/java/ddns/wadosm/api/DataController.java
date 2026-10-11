package ddns.wadosm.api;

import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Serves all collected data for now; filtering will narrow it down.
 */
@Controller("/api")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class DataController {

    static final String DEFAULT_CHANGES_PERIOD = "7d";

    private final DataStore store;
    private final DataDtos dtos;
    private final Clock clock;

    @Get("/data")
    public Map<DataKind, List<ItemDto>> all() {
        Map<DataKind, List<ItemDto>> all = new EnumMap<>(DataKind.class);
        Stream.of(DataKind.values()).forEach(kind -> all.put(kind, ofKind(kind)));
        return all;
    }

    /**
     * @param kind data kind, e.g. SCHEDULE
     */
    @Get("/data/{kind}")
    public List<ItemDto> ofKind(@PathVariable DataKind kind) {
        return store.items(kind).stream()
                .map(dtos::item)
                .toList();
    }

    /**
     * @param since how far back to look, e.g. 12h, 7d or PT36H
     */
    @Get("/changes{?since}")
    public List<ChangeDto> changes(@QueryValue(defaultValue = DEFAULT_CHANGES_PERIOD) Duration since) {
        return store.changes(Instant.now(clock).minus(since)).stream()
                .map(dtos::change)
                .toList();
    }
}
