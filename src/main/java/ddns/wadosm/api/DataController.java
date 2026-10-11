package ddns.wadosm.api;

import ddns.wadosm.service.DataService;
import ddns.wadosm.store.DataKind;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Serves all collected data for now; filtering will narrow it down.
 */
@Controller("/api")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class DataController {

    static final String DEFAULT_CHANGES_PERIOD = "7d";

    private final DataService service;
    private final DataDtos dtos;

    @Get("/data")
    public Map<DataKind, List<ItemDto>> all() {
        Map<DataKind, List<ItemDto>> all = new EnumMap<>(DataKind.class);
        service.allKinds().forEach((kind, items) -> all.put(kind, items.stream().map(dtos::item).toList()));
        return all;
    }

    /**
     * @param kind data kind, e.g. SCHEDULE
     */
    @Get("/data/{kind}")
    public List<ItemDto> ofKind(@PathVariable DataKind kind) {
        return service.items(kind).stream()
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
}
