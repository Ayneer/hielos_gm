package co.hielosgm.model.access.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-001: a rejected sign-in is a business rule error with its own stable code, the same whatever
 * the reason (ADR-009).
 */
class InvalidCredentialsExceptionTests {

    @Test
    @DisplayName("FR-ACC-001: a rejected sign-in carries the code INVALID_CREDENTIALS and never the reason")
    void carriesStableCode() {
        BusinessRuleException error = new InvalidCredentialsException();

        assertThat(error.code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        assertThat(error).hasMessage("The email or the password is not correct, or the user cannot sign in");
    }
}
