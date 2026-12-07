package traceabilityfixture.valid;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidSampleTests {

    @Test
    @DisplayName("NFR-TST-001: a test that names its requirement")
    void namesItsRequirement() {
    }

    @Test
    @DisplayName("NFR-DATA-002, NFR-SEC-004: a test that names two requirements")
    void namesTwoRequirements() {
    }

    @ParameterizedTest(name = "NFR-TST-001: value {0}")
    @ValueSource(ints = {1, 2})
    void parameterizedTestNamesItsRequirement(int value) {
    }

    void helperWithoutTestAnnotation() {
    }
}
