package ddns.wadosm.librus.session;

import java.util.Optional;

public interface SessionStore {

    Optional<LibrusSession> load();

    void save(LibrusSession session);
}
