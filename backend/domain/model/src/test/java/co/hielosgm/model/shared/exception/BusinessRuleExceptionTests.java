package co.hielosgm.model.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.shared.enums.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-UX-001: a broken business rule carries the stable code that the interface translates.
 */
class BusinessRuleExceptionTests {

    @Test
    @DisplayName("NFR-UX-001: a business rule error keeps its code and its technical message")
    void keepsCodeAndMessage() {
        BusinessRuleException error = new SampleRuleException("The sample rule was broken");

        assertThat(error.code()).isEqualTo(ErrorCode.CONCURRENT_MODIFICATION);
        assertThat(error).hasMessage("The sample rule was broken");
    }

    @Test
    @DisplayName("NFR-UX-001: a business rule error without a code is rejected")
    void rejectsMissingCode() {
        assertThatThrownBy(() -> new BusinessRuleException(null, "No code") {
            private static final long serialVersionUID = 1L;
        }).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("code");
    }

    private static final class SampleRuleException extends BusinessRuleException {

        private static final long serialVersionUID = 1L;

        SampleRuleException(String message) {
            super(ErrorCode.CONCURRENT_MODIFICATION, message);
        }
    }
}
