package ddns.wadosm.store;

import io.micronaut.json.tree.JsonNode;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * The single place where stored models are converted to and from JSON (storage, content hashes, API trees).
 */
@Singleton
@RequiredArgsConstructor
public class ItemCodec {

    private final ObjectMapper objectMapper;

    public String json(Record data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot serialize " + data.getClass().getSimpleName(), e);
        }
    }

    public Record read(ItemType type, String json) {
        try {
            return objectMapper.readValue(json, type.modelClass());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read stored " + type, e);
        }
    }

    public JsonNode tree(Record data) {
        try {
            return objectMapper.readValue(json(data), JsonNode.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot convert " + data.getClass().getSimpleName() + " to JSON tree", e);
        }
    }

    public String contentHash(Record data) {
        return Hashes.sha256(json(data));
    }
}
