package co.hielosgm.model.access.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ACC-002: the new password breaks the password rules. Nothing changes and the link still serves.
 * The API answers it with the code {@link ErrorCode#PASSWORD_TOO_WEAK} (NFR-UX-001).
 */
public class PasswordTooWeakException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error with the rule that the password breaks; the message never carries the password.
     *
     * @param brokenRule what the password lacks, for example {@code it has no digit}
     */
    public PasswordTooWeakException(String brokenRule) {
        super(ErrorCode.PASSWORD_TOO_WEAK, "The new password breaks the password rules: " + brokenRule);
    }
}
