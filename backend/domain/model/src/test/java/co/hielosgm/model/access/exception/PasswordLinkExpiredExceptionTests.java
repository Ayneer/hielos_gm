package co.hielosgm.model.access.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-002: an expired password link is a business rule error with its own stable code.
 */
class PasswordLinkExpiredExceptionTests {

    @Test
    @DisplayName("FR-ACC-002: an expired link carries the code PASSWORD_LINK_EXPIRED and its expiry")
    void carriesStableCode() {
        BusinessRuleException error = new PasswordLinkExpiredException(Instant.parse("2026-12-15T15:30:00Z"));

        assertThat(error.code()).isEqualTo(ErrorCode.PASSWORD_LINK_EXPIRED);
        assertThat(error).hasMessageContaining("2026-12-15T15:30:00Z");
    }
}
