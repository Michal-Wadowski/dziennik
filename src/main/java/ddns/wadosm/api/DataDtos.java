package ddns.wadosm.api;

import ddns.wadosm.store.ItemCodec;
import ddns.wadosm.store.StoredChange;
import ddns.wadosm.store.StoredItem;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

/**
 * Maps stored documents to API DTOs, keeping storage details (e.g. hashes) internal.
 */
@Singleton
@RequiredArgsConstructor
public class DataDtos {

    private final ItemCodec codec;

    public ItemDto item(StoredItem item) {
        return new ItemDto(item.key(), item.scope(), item.type(), codec.tree(item.data()), item.firstSeenAt(), item.updatedAt());
    }

    public ChangeDto change(StoredChange change) {
        return new ChangeDto(change.kind(), change.key(), change.type(), change.itemType(),
                change.data().map(codec::tree).orElse(null), change.at());
    }
}
