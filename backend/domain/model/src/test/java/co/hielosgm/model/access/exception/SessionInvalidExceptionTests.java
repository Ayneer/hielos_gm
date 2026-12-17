package co.hielosgm.model.access.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-003: a request without a working session is a business rule error with its own stable code,
 * the same whatever the reason (ADR-009).
 */
class SessionInvalidExceptionTests {

    @Test
    @DisplayName("FR-ACC-003: a missing, unknown, expired or closed session carries the code SESSION_INVALID")
    void carriesStableCode() {
        BusinessRuleException error = new SessionInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.SESSION_INVALID);
        assertThat(error).hasMessage("There is no session, or it expired or was closed");
    }
}
