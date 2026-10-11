package ddns.wadosm.calendar;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.context.annotation.Requires;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Access tokens of the service account, cached until shortly before they expire.
 */
@Singleton
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class GoogleAccessTokens {

    static final String CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events";
    private static final String JWT_BEARER_GRANT = "urn:ietf:params:oauth:grant-type:jwt-bearer";
    private static final Duration EXPIRY_MARGIN = Duration.ofMinutes(1);

    private final HttpClient oauth;
    private final ServiceAccountKey key;
    private final Clock clock;
    private Optional<CachedToken> cached = Optional.empty();

    public GoogleAccessTokens(@Client(id = "google-oauth") HttpClient oauth, CalendarProperties properties, ObjectMapper objectMapper,
                              Clock clock) {
        this.oauth = oauth;
        this.key = readKey(objectMapper, Path.of(properties.credentialsFile()));
        this.clock = clock;
    }

    public synchronized String token() {
        Instant now = Instant.now(clock);
        return cached.filter(token -> token.validUntil().isAfter(now))
                .orElseGet(() -> {
                    CachedToken fresh = fetch(now);
                    cached = Optional.of(fresh);
                    return fresh;
                })
                .value();
    }

    private CachedToken fetch(Instant now) {
        Map<String, String> form = Map.of("grant_type", JWT_BEARER_GRANT, "assertion", JwtAssertion.create(key, CALENDAR_EVENTS_SCOPE, now));
        TokenResponse response = oauth.toBlocking().retrieve(
                HttpRequest.POST(URI.create(key.tokenUri()).getPath(), form).contentType(MediaType.APPLICATION_FORM_URLENCODED_TYPE),
                TokenResponse.class);
        return new CachedToken(response.accessToken(), now.plusSeconds(response.expiresIn()).minus(EXPIRY_MARGIN));
    }

    private static ServiceAccountKey readKey(ObjectMapper objectMapper, Path file) {
        try {
            return objectMapper.readValue(Files.readAllBytes(file), ServiceAccountKey.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read Google service account key " + file, e);
        }
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(@JsonProperty("access_token") String accessToken,
                         @JsonProperty("expires_in") long expiresIn) {
    }

    private record CachedToken(String value, Instant validUntil) {
    }
}
