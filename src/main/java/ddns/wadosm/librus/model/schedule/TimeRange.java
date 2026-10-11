package ddns.wadosm.librus.model.schedule;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalTime;

@Serdeable
public record TimeRange(LocalTime from, LocalTime to) {
}
