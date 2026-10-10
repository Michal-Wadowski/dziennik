package ddns.wadosm;


import io.micronaut.runtime.EmbeddedApplication;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

import jakarta.inject.Inject;

@MicronautTest
class DziennikTest {

    @Inject
    EmbeddedApplication<?> application;

    @Test
    void test_it_works() {
        Assertions.assertTrue(application.isRunning());
    }

}
