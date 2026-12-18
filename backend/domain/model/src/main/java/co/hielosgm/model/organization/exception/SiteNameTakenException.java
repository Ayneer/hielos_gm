package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ORG-003: another site of the organization already has the name, without regard to capital
 * letters. The API answers it with the code {@link ErrorCode#SITE_NAME_TAKEN}.
 */
public class SiteNameTakenException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public SiteNameTakenException() {
        super(ErrorCode.SITE_NAME_TAKEN, "Another site of the organization has this name");
    }
}
