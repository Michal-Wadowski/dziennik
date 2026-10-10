package ddns.wadosm.librus.session;

import ddns.wadosm.librus.http.Cookies;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.util.Optional;

/**
 * Cookies are host-only on Librus, so each host keeps its own jar. Content is fetched from synergia and wiadomosci;
 * api cookies (e.g. DeviceCookie) are kept for future logins.
 */
@Serdeable
public record LibrusSession(Cookies api, Cookies synergia, Cookies wiadomosci, Instant createdAt) {

    // Sessions stored before a host was supported have no jar for it
    public LibrusSession {
        wiadomosci = Optional.ofNullable(wiadomosci).orElseGet(Cookies::empty);
    }

    public LibrusSession withSynergia(Cookies updatedSynergia) {
        return new LibrusSession(api, updatedSynergia, wiadomosci, createdAt);
    }

    public LibrusSession withWiadomosci(Cookies updatedWiadomosci) {
        return new LibrusSession(api, synergia, updatedWiadomosci, createdAt);
    }
}
