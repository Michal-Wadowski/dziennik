package ddns.wadosm.librus.auth;

import ddns.wadosm.librus.HomePage;
import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.session.LibrusSession;
import ddns.wadosm.librus.session.SessionStore;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Logs in to live Librus and stores the session for other live tests. Run explicitly when the login flow needs checking.
 */
@Slf4j
@Tag("live")
@MicronautTest
class LibrusLoginLiveTest {

    @Inject
    LibrusAuthenticator authenticator;

    @Inject
    SessionStore sessionStore;

    @Inject
    LibrusConnector connector;

    @Test
    void logs_in_and_stores_session() {
        LibrusSession session = authenticator.logIn();
        sessionStore.save(session);

        String homePage = connector.fetchHtml(HomePage.PATH);

        assertThat(HomePage.luckyNumber(homePage)).as("lucky number on home page").isPresent();
        log.info("Lucky number: {}", HomePage.luckyNumber(homePage).orElseThrow());
    }
}
