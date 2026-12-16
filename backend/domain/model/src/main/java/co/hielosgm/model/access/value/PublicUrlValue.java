package co.hielosgm.model.access.value;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * FR-ACC-009: the address where users open the application, on which the links sent by email are
 * built, for example {@code https://app.hielosgm.co}.
 *
 * @param value the address, without surrounding spaces or a final slash
 */
public record PublicUrlValue(String value) {

    /**
     * Normalizes the address and rejects one that is missing or is not an http or https URL with a host
     * and without query or fragment.
     */
    public PublicUrlValue {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("The public address of the application is required");
        }
        URI address;
        try {
            address = new URI(value.strip());
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("The public address of the application is not a valid URL",
                    exception);
        }
        boolean web = "https".equals(address.getScheme()) || "http".equals(address.getScheme());
        if (!web || address.getHost() == null || address.getQuery() != null || address.getFragment() != null) {
            throw new IllegalArgumentException(
                    "The public address of the application must be an http or https URL without query");
        }
        value = address.toString();
        if (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
    }

    /**
     * Returns the full link to a path of the application.
     *
     * @param path the path, starting with a slash, with its query if it has one
     */
    public String buildLink(String path) {
        return value + path;
    }

    @Override
    public String toString() {
        return value;
    }
}
