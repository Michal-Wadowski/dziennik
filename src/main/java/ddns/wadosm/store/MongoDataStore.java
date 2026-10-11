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
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Items are documents keyed by their sync key, holding the model as JSON under "data"; changes go to their own collection.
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
    private static final JsonWriterSettings PLAIN_JSON = JsonWriterSettings.builder().outputMode(JsonMode.RELAXED).build();

    private final MongoDatabase database;
    private final ItemCodec codec;

    public MongoDataStore(MongoClient client, @Value("${dziennik.mongodb.database}") String databaseName, ItemCodec codec) {
        this.database = client.getDatabase(databaseName);
        this.codec = codec;
    }

    @Override
    public Map<String, StoredHash> hashes(DataKind kind, Set<String> scopes) {
        return collection(kind).find(Filters.in(SCOPE, scopes))
                .projection(Projections.include(TYPE, HASH))
                .into(new ArrayList<>()).stream()
                .collect(Collectors.toMap(
                        document -> document.getString(ID),
                        document -> new StoredHash(ItemType.fromStored(document.getString(TYPE)), document.getString(HASH))));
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
    public List<StoredItem> items(DataKind kind) {
        return items(kind, Filters.empty());
    }

    @Override
    public List<StoredItem> items(DataKind kind, Set<String> scopes) {
        return items(kind, Filters.in(SCOPE, scopes));
    }

    private List<StoredItem> items(DataKind kind, Bson filter) {
        return collection(kind).find(filter)
                .sort(Sorts.ascending(ID))
                .into(new ArrayList<>()).stream()
                .map(document -> {
                    ItemType type = ItemType.fromStored(document.getString(TYPE));
                    return new StoredItem(
                            document.getString(ID),
                            kind,
                            document.getString(SCOPE),
                            type,
                            codec.read(type, json(document.get(DATA, Document.class))),
                            document.getString(HASH),
                            instant(document.get(FIRST_SEEN_AT)),
                            instant(document.get(UPDATED_AT)));
                })
                .toList();
    }

    @Override
    public List<StoredChange> changes(Instant since) {
        return database.getCollection(CHANGES_COLLECTION).find(Filters.or(
                        Filters.gte(AT, Date.from(since)),
                        Filters.gte(AT, since.toString())))
                .sort(Sorts.descending(AT))
                .into(new ArrayList<>()).stream()
                .flatMap(document -> DataKind.fromCollection(document.getString(KIND)).stream()
                        .map(kind -> change(kind, document)))
                .toList();
    }

    private StoredChange change(DataKind kind, Document document) {
        ItemType type = ItemType.fromStored(document.getString(ITEM_TYPE));
        return new StoredChange(
                kind,
                document.getString(KEY),
                ChangeType.valueOf(document.getString(CHANGE)),
                type,
                Optional.ofNullable(document.get(DATA, Document.class)).map(data -> codec.read(type, json(data))),
                instant(document.get(AT)));
    }

    private MongoCollection<Document> collection(DataKind kind) {
        return database.getCollection(kind.collection());
    }

    private Bson update(HashedItem upsert, Instant at) {
        return Updates.combine(
                Updates.set(SCOPE, upsert.item().scope()),
                Updates.set(TYPE, upsert.item().type().name()),
                Updates.set(HASH, upsert.hash()),
                Updates.set(DATA, Document.parse(codec.json(upsert.item().data()))),
                Updates.set(UPDATED_AT, Date.from(at)),
                Updates.setOnInsert(FIRST_SEEN_AT, Date.from(at)));
    }

    // String ids keep change documents free of ObjectId
    private Document changeDocument(Change change, Instant at) {
        Document document = new Document(ID, UUID.randomUUID().toString())
                .append(KIND, change.kind().collection())
                .append(KEY, change.key())
                .append(CHANGE, change.type().name())
                .append(ITEM_TYPE, change.itemType().name())
                .append(AT, Date.from(at));
        change.data().ifPresent(data -> document.append(DATA, Document.parse(codec.json(data))));
        return document;
    }

    private static String json(Document data) {
        return Optional.ofNullable(data).map(document -> document.toJson(PLAIN_JSON)).orElse("{}");
    }

    // Documents written before timestamps were stored as dates hold ISO strings
    private static Instant instant(Object value) {
        return switch (value) {
            case Date date -> date.toInstant();
            case String text -> Instant.parse(text);
            case null, default -> Instant.EPOCH;
        };
    }
}
