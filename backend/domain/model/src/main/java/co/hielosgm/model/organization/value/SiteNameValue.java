package co.hielosgm.model.organization.value;

import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import java.util.Locale;

/**
 * FR-ORG-003: the name of a site, without the spaces around it and of up to {@value #MAX_LENGTH}
 * characters. It is unique in the organization without regard to capital letters.
 *
 * @param value the name as it is saved and shown
 */
public record SiteNameValue(String value) {

    /** Longest name, the length of the column {@code organization.site.name}. */
    public static final int MAX_LENGTH = 100;

    /**
     * Removes the spaces around the name and rejects an empty or too long one.
     *
     * @throws SiteNameInvalidException if the name is missing, blank or too long
     */
    public SiteNameValue {
        if (value == null || value.isBlank() || value.strip().length() > MAX_LENGTH) {
            throw new SiteNameInvalidException();
        }
        value = value.strip();
    }

    /**
     * Tells whether both are the same name without regard to capital letters, as the database compares
     * them.
     */
    public boolean sameAs(SiteNameValue other) {
        return value.toLowerCase(Locale.ROOT).equals(other.value.toLowerCase(Locale.ROOT));
    }
}
