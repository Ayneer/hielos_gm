package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;

/**
 * FR-ORG-002: the storage location does not exist in the active site: it does not exist at all, or it
 * belongs to another site or organization. All answer the same, so the answer reveals nothing of other
 * sites. The API answers it with the code {@link ErrorCode#RESOURCE_NOT_FOUND}.
 */
public class StorageLocationNotFoundException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the storage location that was asked for.
     */
    public StorageLocationNotFoundException(UUID storageLocationId) {
        super(ErrorCode.RESOURCE_NOT_FOUND,
                "The storage location " + storageLocationId + " does not exist in the active site");
    }
}
