package ddns.wadosm.store;

import java.time.Instant;
import java.util.Optional;

/**
 * Stored state of one synchronized item.
 *
 * @param data the model, an instance of the type's model class
 */
public record StoredItem(String key, DataKind kind, String scope, ItemType type, Record data, String hash, Instant firstSeenAt,
                         Instant updatedAt) {

    public StoredItem {
        if (!type.modelClass().isInstance(data)) {
            throw new IllegalArgumentException(type + " cannot hold " + data.getClass().getSimpleName());
        }
    }

    public <T extends Record> Optional<T> data(Class<T> modelClass) {
        return Optional.of(data).filter(modelClass::isInstance).map(modelClass::cast);
    }
}
