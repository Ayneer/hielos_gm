package co.hielosgm.model.access.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ACC-001: the sign-in is rejected. The email has no account, the password is not correct or the
 * user cannot sign in; the error is the same in every case, so it never tells which emails have an
 * account (ADR-009). The API answers it with the code {@link ErrorCode#INVALID_CREDENTIALS}.
 */
public class InvalidCredentialsException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error; the message never carries the email, the password or the reason.
     */
    public InvalidCredentialsException() {
        super(ErrorCode.INVALID_CREDENTIALS,
                "The email or the password is not correct, or the user cannot sign in");
    }
}
