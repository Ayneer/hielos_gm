package traceabilityfixture.invalid.parameterizedwithoutid;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SampleTests {

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void usesDefaultName(int value) {
    }
}
