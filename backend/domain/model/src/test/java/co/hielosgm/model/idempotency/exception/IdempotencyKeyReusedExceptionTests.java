package co.hielosgm.model.idempotency.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-UX-001: a reused idempotency key is a business rule error with its own stable code.
 */
class IdempotencyKeyReusedExceptionTests {

    @Test
    @DisplayName("NFR-UX-001: a reused idempotency key carries the code IDEMPOTENCY_KEY_REUSED")
    void carriesStableCode() {
        IdempotencyKeyValue key = new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));

        BusinessRuleException error = new IdempotencyKeyReusedException(key);

        assertThat(error.code()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED);
        assertThat(error).hasMessageContaining("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73");
    }
}
