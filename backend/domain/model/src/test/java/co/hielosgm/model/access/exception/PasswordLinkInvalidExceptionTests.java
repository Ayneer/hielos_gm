package co.hielosgm.model.access.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-002: a password link that does not exist or was already used is a business rule error with
 * its own stable code.
 */
class PasswordLinkInvalidExceptionTests {

    @Test
    @DisplayName("FR-ACC-002: an unknown or used link carries the code PASSWORD_LINK_INVALID")
    void carriesStableCode() {
        BusinessRuleException error = new PasswordLinkInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.PASSWORD_LINK_INVALID);
        assertThat(error).hasMessageContaining("does not exist or was already used");
    }
}
