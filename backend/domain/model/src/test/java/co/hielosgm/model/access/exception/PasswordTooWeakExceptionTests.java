package co.hielosgm.model.access.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-002: a new password that breaks the password rules is a business rule error with its own
 * stable code, and its message never carries the password.
 */
class PasswordTooWeakExceptionTests {

    @Test
    @DisplayName("FR-ACC-002: a weak password carries the code PASSWORD_TOO_WEAK and only the broken rule")
    void carriesStableCode() {
        BusinessRuleException error = new PasswordTooWeakException("it has no digit");

        assertThat(error.code()).isEqualTo(ErrorCode.PASSWORD_TOO_WEAK);
        assertThat(error).hasMessage("The new password breaks the password rules: it has no digit");
    }
}
