package ddns.wadosm.librus.session;

import ddns.wadosm.librus.http.Cookies;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

/**
 * Cookies are host-only on Librus, so api.librus.pl and synergia.librus.pl are kept separately.
 * Content is fetched from synergia; api cookies (e.g. DeviceCookie) are kept for future logins.
 */
@Serdeable
public record LibrusSession(Cookies api, Cookies synergia, Instant createdAt) {

    public LibrusSession withSynergia(Cookies updatedSynergia) {
        return new LibrusSession(api, updatedSynergia, createdAt);
    }
}
