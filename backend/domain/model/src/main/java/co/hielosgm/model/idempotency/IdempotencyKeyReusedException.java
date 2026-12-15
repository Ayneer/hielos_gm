package co.hielosgm.model.idempotency;

import co.hielosgm.model.shared.BusinessRuleException;
import co.hielosgm.model.shared.ErrorCode;

/**
 * NFR-DATA-003: a request arrived with a key that a different request already used, in the same
 * organization. Nothing of the new request is saved. The API answers it with the code
 * {@link ErrorCode#IDEMPOTENCY_KEY_REUSED} (NFR-UX-001).
 */
public class IdempotencyKeyReusedException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the given key.
     */
    public IdempotencyKeyReusedException(IdempotencyKey key) {
        super(ErrorCode.IDEMPOTENCY_KEY_REUSED,
                "The idempotency key " + key.value() + " was already used by a different request");
    }
}
