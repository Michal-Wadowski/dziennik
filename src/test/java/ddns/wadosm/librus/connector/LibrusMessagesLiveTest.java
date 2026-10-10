package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.session.SessionStore;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Fetches the live inbox with the stored session; opens the messages session from synergia when needed.
 * Logs only counts - messages are personal data.
 */
@Slf4j
@Tag("live")
@MicronautTest
class LibrusMessagesLiveTest {

    private static final String INBOX_FIRST_PAGE = "/api/inbox/messages?page=1&limit=10";

    @Inject
    SessionStore sessionStore;

    @Inject
    LibrusConnector connector;

    @BeforeEach
    void requireStoredSession() {
        assumeTrue(sessionStore.load().isPresent(), "No stored session - run LibrusLoginLiveTest first");
    }

    @Test
    void fetches_inbox() {
        @SuppressWarnings("unchecked")
        Map<String, Object> inbox = connector.fetchMessagesJson(INBOX_FIRST_PAGE, Map.class);

        assertThat(inbox).containsKeys("data", "total");
        assertThat(inbox.get("data")).isInstanceOf(List.class);
        log.info("Inbox: {} messages in total, {} on first page", inbox.get("total"), ((List<?>) inbox.get("data")).size());
    }
}
