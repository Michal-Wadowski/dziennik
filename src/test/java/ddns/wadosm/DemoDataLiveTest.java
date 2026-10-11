package ddns.wadosm;

import com.mongodb.client.MongoClient;
import ddns.wadosm.store.DataKind;
import ddns.wadosm.store.MongoDataStore;
import io.micronaut.context.annotation.Property;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fills the "dziennik_demo" database with the anonymised raw responses, for working on the web app without personal
 * data: run the app with dziennik.mongodb.database=dziennik_demo and dziennik.sync.enabled=false.
 */
@Tag("live")
@MicronautTest(propertySources = "file:.librus/secrets.yml")
@Property(name = "dziennik.mongodb.database", value = DemoDataLiveTest.DEMO_DATABASE)
class DemoDataLiveTest {

    static final String DEMO_DATABASE = "dziennik_demo";

    @Inject
    MongoClient client;

    @Inject
    MongoDataStore store;

    @Test
    void fills_demo_database_with_anonymised_data() {
        client.getDatabase(DEMO_DATABASE).drop();

        RawResponsesStore.collectInto(store);

        assertThat(store.items(DataKind.SCHEDULE)).isNotEmpty();
        assertThat(store.items(DataKind.EVENTS)).isNotEmpty();
    }
}
