package ddns.wadosm.store;

/**
 * One item to keep in sync.
 *
 * @param key   stable identity across fetches; a changed key means the item was removed and another added
 * @param scope part of the data the item was fetched with (e.g. a month); removals are limited to fetched scopes
 * @param type  model type, e.g. "LessonEvent"
 * @param json  the model as JSON
 */
public record SyncItem(String key, String scope, String type, String json) {
}
