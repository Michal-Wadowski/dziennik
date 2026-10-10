package ddns.wadosm.librus;

import io.micronaut.context.annotation.ConfigurationProperties;

@ConfigurationProperties("librus")
public record LibrusProperties(String usernameFile, String passwordFile, String sessionFile) {
}
