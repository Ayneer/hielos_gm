package co.hielosgm.model.idempotency.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * NFR-DATA-003: a key, and the request that claims it, are always complete.
 */
class IdempotencyRecordTests {

    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final IdempotencyKeyValue KEY =
            new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));

    @Test
    @DisplayName("NFR-DATA-003: a missing idempotency key is rejected")
    void rejectsMissingKey() {
        assertThatThrownBy(() -> new IdempotencyKeyValue(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-DATA-003: the key travels in the header Idempotency-Key")
    void namesTheHeader() {
        assertThat(IdempotencyKeyValue.HEADER).isEqualTo("Idempotency-Key");
    }

    @Test
    @DisplayName("NFR-DATA-003: a request without organization or key is rejected")
    void rejectsMissingOrganizationOrKey() {
        assertThatThrownBy(() -> new IdempotencyRecord(null, KEY, "sales.register-sale", "abc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IdempotencyRecord(ORGANIZATION, null, "sales.register-sale", "abc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "NFR-DATA-003: the operation \"{0}\" is rejected")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void rejectsMissingOperation(String operation) {
        assertThatThrownBy(() -> new IdempotencyRecord(ORGANIZATION, KEY, operation, "abc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "NFR-DATA-003: the request fingerprint \"{0}\" is rejected")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void rejectsMissingFingerprint(String fingerprint) {
        assertThatThrownBy(() -> new IdempotencyRecord(ORGANIZATION, KEY, "sales.register-sale", fingerprint))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-DATA-003: the same operation with the same fingerprint is the same request")
    void sameOperationAndFingerprintIsSameRequest() {
        IdempotencyRecord first = new IdempotencyRecord(ORGANIZATION, KEY, "sales.register-sale", "abc");

        assertThat(first.sameRequestAs(new IdempotencyRecord(ORGANIZATION, KEY, "sales.register-sale", "abc")))
                .isTrue();
    }

    @Test
    @DisplayName("NFR-DATA-003: a different fingerprint or operation with the same key is a different request")
    void differentFingerprintOrOperationIsDifferentRequest() {
        IdempotencyRecord first = new IdempotencyRecord(ORGANIZATION, KEY, "sales.register-sale", "abc");

        assertThat(first.sameRequestAs(new IdempotencyRecord(ORGANIZATION, KEY, "sales.register-sale", "xyz")))
                .isFalse();
        assertThat(first.sameRequestAs(new IdempotencyRecord(ORGANIZATION, KEY, "finance.register-payment", "abc")))
                .isFalse();
    }

    @Test
    @DisplayName("NFR-DATA-003: the error of a reused key names the key")
    void reusedKeyErrorNamesTheKey() {
        assertThat(new IdempotencyKeyReusedException(KEY)).hasMessageContaining(KEY.value().toString());
    }
}
