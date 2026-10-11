package ddns.wadosm.api;

import ddns.wadosm.librus.client.MessagesClient;
import ddns.wadosm.service.DataService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import lombok.RequiredArgsConstructor;

/**
 * Full messages, fetched from Librus on request. Opening an unread message there may mark it as read, as in Librus itself.
 */
@Controller("/api/messages")
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class MessagesController {

    private final DataService service;
    private final MessagesClient messages;

    /**
     * Only messages of the collected inbox, so the endpoint cannot be used to fetch arbitrary Librus messages.
     */
    @Get("/{id}")
    public HttpResponse<MessageDto> message(@PathVariable long id) {
        if (!service.hasMessage(id)) {
            return HttpResponse.notFound();
        }
        return HttpResponse.ok(MessageDto.from(messages.message(id)));
    }
}
