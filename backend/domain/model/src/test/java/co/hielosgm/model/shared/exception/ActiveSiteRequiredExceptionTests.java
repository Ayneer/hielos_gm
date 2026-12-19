package co.hielosgm.model.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-002: a request on the records of a site that does not name the active site is a business rule
 * error with its own stable code.
 */
class ActiveSiteRequiredExceptionTests {

    @Test
    @DisplayName("FR-ORG-002: a request without active site carries the code ACTIVE_SITE_REQUIRED")
    void carriesStableCode() {
        BusinessRuleException error = new ActiveSiteRequiredException();

        assertThat(error.code()).isEqualTo(ErrorCode.ACTIVE_SITE_REQUIRED);
        assertThat(error).hasMessage("The request does not name the active site");
    }
}
