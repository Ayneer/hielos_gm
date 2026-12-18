package co.hielosgm.model.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-003: an action that the requester may not do is a business rule error with its own stable
 * code.
 */
class AccessDeniedExceptionTests {

    @Test
    @DisplayName("FR-ORG-003: an action without permission carries the code ACCESS_DENIED")
    void carriesStableCode() {
        BusinessRuleException error = new AccessDeniedException();

        assertThat(error.code()).isEqualTo(ErrorCode.ACCESS_DENIED);
        assertThat(error).hasMessage("The requester may not do this action");
    }
}
