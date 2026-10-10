package ddns.wadosm.librus.http;

import io.micronaut.serde.annotation.Serdeable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Serdeable
public record Cookies(Map<String, String> values) {

    private static final String ATTRIBUTES_SEPARATOR = ";";
    private static final String NAME_VALUE_SEPARATOR = "=";
    private static final String COOKIES_JOINER = "; ";

    // Serialization omits empty maps, so a stored empty jar comes back without values
    public Cookies {
        values = Optional.ofNullable(values).orElseGet(Map::of);
    }

    public static Cookies empty() {
        return new Cookies(Map.of());
    }

    // The same cookie may be set several times in one response; like a browser, the last value wins
    public Cookies with(List<String> setCookieHeaders) {
        Map<String, String> merged = new LinkedHashMap<>(values);
        setCookieHeaders.stream()
                .map(setCookie -> setCookie.split(ATTRIBUTES_SEPARATOR)[0].trim())
                .filter(nameValue -> nameValue.contains(NAME_VALUE_SEPARATOR))
                .forEach(nameValue -> {
                    int separatorIndex = nameValue.indexOf(NAME_VALUE_SEPARATOR);
                    merged.put(nameValue.substring(0, separatorIndex), nameValue.substring(separatorIndex + 1));
                });
        return new Cookies(Collections.unmodifiableMap(merged));
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public boolean contains(String name) {
        return values.containsKey(name);
    }

    public Optional<String> header() {
        return values.isEmpty()
                ? Optional.empty()
                : Optional.of(values.entrySet().stream()
                        .map(cookie -> cookie.getKey() + NAME_VALUE_SEPARATOR + cookie.getValue())
                        .collect(Collectors.joining(COOKIES_JOINER)));
    }
}
