package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;

/**
 * FR-ORG-003: the site does not exist, or it belongs to another organization; both answer the same, so
 * the answer reveals nothing of other organizations. The API answers it with the code
 * {@link ErrorCode#RESOURCE_NOT_FOUND}.
 */
public class SiteNotFoundException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the site that was asked for.
     */
    public SiteNotFoundException(UUID siteId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "The site " + siteId + " does not exist in the organization");
    }
}
