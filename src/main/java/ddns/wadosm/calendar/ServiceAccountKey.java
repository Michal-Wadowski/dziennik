package ddns.wadosm.calendar;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Fields used from a Google service account JSON key.
 */
@Serdeable
@JsonIgnoreProperties(ignoreUnknown = true)
record ServiceAccountKey(
        @JsonProperty("client_email") String clientEmail,
        @JsonProperty("private_key") String privateKey,
        @JsonProperty("token_uri") String tokenUri) {

    // Never print the private key
    @Override
    public String toString() {
        return "ServiceAccountKey[clientEmail=" + clientEmail + ", privateKey=***, tokenUri=" + tokenUri + "]";
    }
}
