package ddns.wadosm.calendar;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;

@Singleton
@Requires(property = "dziennik.calendar.enabled", value = "true")
public class MongoExportStateStore implements ExportStateStore {

    private static final String COLLECTION = "calendar_export";
    private static final String ID = "_id";
    private static final String HASH = "hash";
    private static final String EXPORTED_AT = "exportedAt";

    private final MongoCollection<Document> collection;

    public MongoExportStateStore(MongoClient client, @Value("${dziennik.mongodb.database}") String databaseName) {
        this.collection = client.getDatabase(databaseName).getCollection(COLLECTION);
    }

    @Override
    public Map<String, String> exportedHashes() {
        return collection.find().into(new ArrayList<>()).stream()
                .collect(Collectors.toMap(document -> document.getString(ID), document -> document.getString(HASH)));
    }

    @Override
    public void exported(String eventId, String hash, Instant at) {
        collection.replaceOne(Filters.eq(ID, eventId), new Document(ID, eventId).append(HASH, hash).append(EXPORTED_AT, at.toString()),
                new ReplaceOptions().upsert(true));
    }

    @Override
    public void removed(String eventId) {
        collection.deleteOne(Filters.eq(ID, eventId));
    }
}
