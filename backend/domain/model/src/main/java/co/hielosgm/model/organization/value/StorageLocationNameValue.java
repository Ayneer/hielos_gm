package co.hielosgm.model.organization.value;

import co.hielosgm.model.organization.exception.StorageLocationNameInvalidException;

/**
 * FR-ORG-002: the name of a storage location, without the spaces around it and of up to
 * {@value #MAX_LENGTH} characters.
 *
 * @param value the name as it is saved and shown
 */
public record StorageLocationNameValue(String value) {

    /** Longest name, the length of the column {@code organization.storage_location.name}. */
    public static final int MAX_LENGTH = 100;

    /**
     * Removes the spaces around the name and rejects an empty or too long one.
     *
     * @throws StorageLocationNameInvalidException if the name is missing, blank or too long
     */
    public StorageLocationNameValue {
        if (value == null || value.isBlank() || value.strip().length() > MAX_LENGTH) {
            throw new StorageLocationNameInvalidException();
        }
        value = value.strip();
    }
}
