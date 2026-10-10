package ddns.wadosm.librus.connector;

import ddns.wadosm.librus.HomePage;
import ddns.wadosm.librus.session.SessionStore;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Fetches live content with the session stored by {@link LibrusLoginLiveTest}. Logs in again only if Librus rejects it.
 */
@Slf4j
@Tag("live")
@MicronautTest
class LibrusConnectorLiveTest {

    @Inject
    SessionStore sessionStore;

    @Inject
    LibrusConnector connector;

    @BeforeEach
    void requireStoredSession() {
        assumeTrue(sessionStore.load().isPresent(), "No stored session - run LibrusLoginLiveTest first");
    }

    @Test
    void fetches_home_page() {
        String homePage = connector.fetchHtml(HomePage.PATH);

        assertThat(HomePage.luckyNumber(homePage)).as("lucky number on home page").isPresent();
        log.info("Lucky number: {}", HomePage.luckyNumber(homePage).orElseThrow());
    }
}
