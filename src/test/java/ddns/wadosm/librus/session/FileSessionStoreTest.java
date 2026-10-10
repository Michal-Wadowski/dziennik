package ddns.wadosm.librus.session;

import ddns.wadosm.librus.LibrusProperties;
import ddns.wadosm.librus.http.Cookies;

import io.micronaut.serde.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FileSessionStoreTest {

    private static final Instant CREATED_AT = Instant.parse("2026-10-10T10:00:00Z");
    private static final LibrusSession SESSION = new LibrusSession(
            Cookies.empty().with(List.of("DeviceCookie=dev")),
            Cookies.empty().with(List.of("DZIENNIKSID=A13~abc", "oauth_token=tok%3D")),
            Cookies.empty().with(List.of("DZIENNIKSID=A30~msg")),
            CREATED_AT);

    @TempDir
    Path tempDir;

    @Test
    void isEmptyWhenNoSessionSaved() {
        assertThat(store(tempDir.resolve("session.json")).load()).isEmpty();
    }

    @Test
    void loadsSavedSession() {
        FileSessionStore store = store(tempDir.resolve("nested/dir/session.json"));

        store.save(SESSION);

        assertThat(store.load()).contains(SESSION);
    }

    @Test
    void loadsSessionWithEmptyCookieJar() {
        FileSessionStore store = store(tempDir.resolve("session.json"));
        LibrusSession withoutMessages = SESSION.withWiadomosci(Cookies.empty());

        store.save(withoutMessages);

        assertThat(store.load()).hasValueSatisfying(session -> {
            assertThat(session).isEqualTo(withoutMessages);
            assertThat(session.wiadomosci().isEmpty()).isTrue();
        });
    }

    @Test
    void replacesPreviousSession() {
        FileSessionStore store = store(tempDir.resolve("session.json"));
        LibrusSession refreshed = SESSION.withSynergia(Cookies.empty().with(List.of("oauth_token=new")));

        store.save(SESSION);
        store.save(refreshed);

        assertThat(store.load()).contains(refreshed);
    }

    @Test
    void isReadableOnlyByOwner() throws IOException {
        Path sessionFile = tempDir.resolve("session.json");

        store(sessionFile).save(SESSION);

        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(sessionFile))).isEqualTo("rw-------");
    }

    @Test
    void ignoresCorruptedFile() throws IOException {
        Path sessionFile = tempDir.resolve("session.json");
        Files.writeString(sessionFile, "not json");

        assertThat(store(sessionFile).load()).isEmpty();
    }

    @Test
    void loadsSessionStoredBeforeMessagesWereSupported() throws IOException {
        Path sessionFile = tempDir.resolve("session.json");
        Files.writeString(sessionFile, """
                {"api":{"values":{}},"synergia":{"values":{"oauth_token":"tok"}},"createdAt":"2026-10-10T10:00:00Z"}""");

        assertThat(store(sessionFile).load())
                .hasValueSatisfying(session -> {
                    assertThat(session.synergia().values()).containsEntry("oauth_token", "tok");
                    assertThat(session.wiadomosci().isEmpty()).isTrue();
                });
    }

    private static FileSessionStore store(Path sessionFile) {
        return new FileSessionStore(ObjectMapper.getDefault(), new LibrusProperties("unused", "unused", sessionFile.toString()));
    }
}
