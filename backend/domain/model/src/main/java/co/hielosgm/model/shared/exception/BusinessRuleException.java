package co.hielosgm.model.shared.exception;

import co.hielosgm.model.shared.enums.ErrorCode;

/**
 * NFR-UX-001: a broken business rule, with the stable code that the interface translates (ADR-005).
 *
 * <p>Each rule of the domain that the user can break has its own subclass and {@link ErrorCode}. The
 * message is technical, in English, and only goes to the log; the API answers the Spanish text of the
 * code instead. An invalid argument that only a bug can produce stays an
 * {@link IllegalArgumentException}, which the API answers as {@link ErrorCode#INTERNAL_ERROR}.
 */
public abstract class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;

    /**
     * Creates the error with its code and a technical message.
     *
     * @throws IllegalArgumentException if the code is missing
     */
    protected BusinessRuleException(ErrorCode code, String message) {
        super(message);
        if (code == null) {
            throw new IllegalArgumentException("A business rule error needs its error code");
        }
        this.code = code;
    }

    /**
     * Returns the stable code of the error.
     */
    public ErrorCode code() {
        return code;
    }
}
