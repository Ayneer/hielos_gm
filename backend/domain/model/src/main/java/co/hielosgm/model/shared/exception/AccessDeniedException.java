package co.hielosgm.model.shared.exception;

import co.hielosgm.model.shared.enums.ErrorCode;

/**
 * FR-ORG-003: the requester may not do this action. The API answers it with the code
 * {@link ErrorCode#ACCESS_DENIED}. Permissions by catalog and by site arrive with FR-ACC-007.
 */
public class AccessDeniedException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error; the message names neither the user nor the action.
     */
    public AccessDeniedException() {
        super(ErrorCode.ACCESS_DENIED, "The requester may not do this action");
    }
}
