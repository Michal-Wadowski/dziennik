package ddns.wadosm.store;

/**
 * One item to keep in sync.
 *
 * @param key   stable identity across fetches; a changed key means the item was removed and another added
 * @param scope part of the data the item was fetched with (e.g. a month); removals are limited to fetched scopes
 * @param data  the model, one of {@link ItemType}
 */
public record SyncItem(String key, String scope, Record data) {

    public SyncItem {
        ItemType.of(data);
    }

    public ItemType type() {
        return ItemType.of(data);
    }
}
