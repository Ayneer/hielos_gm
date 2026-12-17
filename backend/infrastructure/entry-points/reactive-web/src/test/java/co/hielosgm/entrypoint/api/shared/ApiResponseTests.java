package co.hielosgm.entrypoint.api.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApiResponseTests {

    @Test
    @DisplayName("FR-ACC-001: a single resource travels as an object in data (ADR-010)")
    void resourceIsWrappedAsObject() {
        ApiResponse<String> response = ApiResponse.of("sale");

        assertThat(response.data()).isEqualTo("sale");
    }

    @Test
    @DisplayName("FR-ACC-001: a collection travels as an array in data (ADR-010)")
    void collectionIsWrappedAsArray() {
        ApiResponse<List<String>> response = ApiResponse.of(List.of("first", "second"));

        assertThat(response.data()).containsExactly("first", "second");
    }
}
