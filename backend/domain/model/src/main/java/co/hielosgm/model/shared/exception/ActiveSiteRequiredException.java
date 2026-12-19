package co.hielosgm.model.shared.exception;

import co.hielosgm.model.shared.enums.ErrorCode;

/**
 * FR-ORG-002: a request on the records of a site does not name the active site (ADR-011). The API
 * answers it with the code {@link ErrorCode#ACTIVE_SITE_REQUIRED}. It lives in {@code shared} because
 * every module with records by site raises it.
 */
public class ActiveSiteRequiredException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public ActiveSiteRequiredException() {
        super(ErrorCode.ACTIVE_SITE_REQUIRED, "The request does not name the active site");
    }
}
