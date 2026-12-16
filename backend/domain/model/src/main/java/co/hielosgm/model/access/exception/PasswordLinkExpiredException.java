package co.hielosgm.model.access.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.time.Instant;

/**
 * FR-ACC-002: the password link expired, so it does not serve; the user asks for a new one. Nothing
 * changes. The API answers it with the code {@link ErrorCode#PASSWORD_LINK_EXPIRED} (NFR-UX-001).
 */
public class PasswordLinkExpiredException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for a link that expired at the given moment.
     */
    public PasswordLinkExpiredException(Instant expiresAt) {
        super(ErrorCode.PASSWORD_LINK_EXPIRED, "The password link expired at " + expiresAt);
    }
}
