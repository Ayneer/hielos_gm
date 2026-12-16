package co.hielosgm.model.access.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ACC-002: the password link does not exist or was already used, so it does not serve. Nothing
 * changes. The API answers it with the code {@link ErrorCode#PASSWORD_LINK_INVALID} (NFR-UX-001).
 */
public class PasswordLinkInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error; the message never carries the token.
     */
    public PasswordLinkInvalidException() {
        super(ErrorCode.PASSWORD_LINK_INVALID, "The password link does not exist or was already used");
    }
}
