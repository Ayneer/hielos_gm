package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ORG-003: the name of the site is empty or longer than
 * {@link co.hielosgm.model.organization.value.SiteNameValue#MAX_LENGTH} characters. The API answers it
 * with the code {@link ErrorCode#SITE_NAME_INVALID}.
 */
public class SiteNameInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public SiteNameInvalidException() {
        super(ErrorCode.SITE_NAME_INVALID, "The site name is empty or longer than 100 characters");
    }
}
