package co.hielosgm.model.access.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ACC-003: the request has no working session. There is no cookie, its token has no session, or the
 * session expired, was closed or belongs to a user who can no longer sign in; the error is the same in
 * every case (ADR-009). The API answers it with the code {@link ErrorCode#SESSION_INVALID}.
 */
public class SessionInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error; the message never carries the token or the reason.
     */
    public SessionInvalidException() {
        super(ErrorCode.SESSION_INVALID, "There is no session, or it expired or was closed");
    }
}
