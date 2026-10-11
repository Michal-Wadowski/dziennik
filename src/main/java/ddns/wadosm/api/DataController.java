package ddns.wadosm.api;

import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.DataStore;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Serves the collected data as stored: per kind, every item with its key, type, data and timestamps.
 */
@Controller("/api")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class DataController {

    private final DataStore store;

    @Get("/data")
    public Map<String, List<Map<String, Object>>> all() {
        Map<String, List<Map<String, Object>>> all = new LinkedHashMap<>();
        Stream.of(DataKind.values()).forEach(kind -> all.put(kind.collection(), store.items(kind)));
        return all;
    }

    @Get("/data/{kind}")
    public HttpResponse<List<Map<String, Object>>> ofKind(@PathVariable String kind) {
        return DataKind.fromCollection(kind)
                .map(found -> HttpResponse.ok(store.items(found)))
                .orElseGet(HttpResponse::notFound);
    }

    /**
     * @param since ISO instant, e.g. 2026-10-10T00:00:00Z; all changes when missing
     */
    @Get("/changes{?since}")
    public List<Map<String, Object>> changes(@Nullable @QueryValue String since) {
        return store.changes(Optional.ofNullable(since).map(Instant::parse));
    }
}
