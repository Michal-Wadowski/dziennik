package ddns.wadosm;

import io.micronaut.context.annotation.Factory;
import jakarta.inject.Singleton;

import java.time.Clock;

@Factory
class ClockFactory {

    // School days and months follow the local calendar (TZ=Europe/Warsaw in the container)
    @Singleton
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
