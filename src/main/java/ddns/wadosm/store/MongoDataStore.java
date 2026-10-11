package ddns.wadosm.store;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Items are documents keyed by their sync key, holding the model under "data". Timestamps are ISO strings, so documents
 * read back serialize to plain JSON.
 */
@Singleton
public class MongoDataStore implements DataStore {

    static final String CHANGES_COLLECTION = "changes";
    private static final String ID = "_id";
    private static final String SCOPE = "scope";
    private static final String TYPE = "type";
    private static final String HASH = "hash";
    private static final String DATA = "data";
    private static final String FIRST_SEEN_AT = "firstSeenAt";
    private static final String UPDATED_AT = "updatedAt";
    private static final String KIND = "kind";
    private static final String KEY = "key";
    private static final String CHANGE = "change";
    private static final String ITEM_TYPE = "itemType";
    private static final String AT = "at";

    private final MongoDatabase database;

    public MongoDataStore(MongoClient client, @Value("${dziennik.mongodb.database}") String databaseName) {
        this.database = client.getDatabase(databaseName);
    }

    @Override
    public Map<String, StoredHash> hashes(DataKind kind, Set<String> scopes) {
        return collection(kind).find(Filters.in(SCOPE, scopes))
                .projection(Projections.include(TYPE, HASH))
                .into(new ArrayList<>()).stream()
                .collect(Collectors.toMap(
                        document -> document.getString(ID),
                        document -> new StoredHash(document.getString(TYPE), document.getString(HASH))));
    }

    @Override
    public void write(DataKind kind, List<HashedItem> upserts, Set<String> removedKeys, List<Change> changes, Instant at) {
        MongoCollection<Document> collection = collection(kind);
        if (!upserts.isEmpty()) {
            collection.bulkWrite(upserts.stream()
                    .map(upsert -> new UpdateOneModel<Document>(Filters.eq(ID, upsert.item().key()), update(upsert, at),
                            new UpdateOptions().upsert(true)))
                    .toList());
        }
        if (!removedKeys.isEmpty()) {
            collection.deleteMany(Filters.in(ID, removedKeys));
        }
        if (!changes.isEmpty()) {
            database.getCollection(CHANGES_COLLECTION).insertMany(changes.stream()
                    .map(change -> changeDocument(change, at))
                    .toList());
        }
    }

    @Override
    public List<Map<String, Object>> items(DataKind kind) {
        return collection(kind).find()
                .sort(Sorts.ascending(ID))
                .into(new ArrayList<>());
    }

    @Override
    public List<Map<String, Object>> changes(Optional<Instant> since) {
        Bson filter = since.map(instant -> Filters.gte(AT, instant.toString())).orElseGet(Filters::empty);
        return database.getCollection(CHANGES_COLLECTION).find(filter)
                .sort(Sorts.descending(AT))
                .into(new ArrayList<>());
    }

    private MongoCollection<Document> collection(DataKind kind) {
        return database.getCollection(kind.collection());
    }

    private static Bson update(HashedItem upsert, Instant at) {
        return Updates.combine(
                Updates.set(SCOPE, upsert.item().scope()),
                Updates.set(TYPE, upsert.item().type()),
                Updates.set(HASH, upsert.hash()),
                Updates.set(DATA, Document.parse(upsert.item().json())),
                Updates.set(UPDATED_AT, at.toString()),
                Updates.setOnInsert(FIRST_SEEN_AT, at.toString()));
    }

    // String ids keep change documents plain JSON (no ObjectId)
    private static Document changeDocument(Change change, Instant at) {
        Document document = new Document(ID, UUID.randomUUID().toString())
                .append(KIND, change.kind().collection())
                .append(KEY, change.key())
                .append(CHANGE, change.type().name())
                .append(ITEM_TYPE, change.itemType())
                .append(AT, at.toString());
        change.json().ifPresent(json -> document.append(DATA, Document.parse(json)));
        return document;
    }
}
