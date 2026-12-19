package co.hielosgm.model.shared.enums;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR-UX-001: the stable error codes that the interface translates are English identifiers and match
 * the {@code code} of the Problem schema of the OpenAPI contract.
 */
class ErrorCodeTests {

    private static final Path OPENAPI = Path.of("..", "docs", "openapi", "hielos-gm.yaml");

    @Test
    @DisplayName("NFR-UX-001: every error code is an English identifier in UPPER_SNAKE_CASE")
    void codesAreUpperSnakeCase() {
        assertThat(ErrorCode.values())
                .isNotEmpty()
                .allSatisfy(code -> assertThat(code.name()).matches("[A-Z]+(_[A-Z]+)*"));
    }

    @Test
    @DisplayName("NFR-UX-001: the error codes are the ones that the backend already raises")
    void initialCodes() {
        assertThat(ErrorCode.values()).extracting(ErrorCode::name).containsExactly(
                "INVALID_REQUEST", "RESOURCE_NOT_FOUND", "IDEMPOTENCY_KEY_REUSED", "CONCURRENT_MODIFICATION",
                "PASSWORD_LINK_INVALID", "PASSWORD_LINK_EXPIRED", "PASSWORD_TOO_WEAK", "INVALID_CREDENTIALS",
                "SESSION_INVALID", "ACCESS_DENIED", "SITE_NAME_INVALID", "SITE_NAME_TAKEN", "ACTIVE_SITE_REQUIRED",
                "STORAGE_LOCATION_NAME_INVALID", "STORAGE_CAPACITY_INVALID", "STORAGE_UNIT_INVALID",
                "MEASUREMENT_UNIT_NAME_INVALID", "MEASUREMENT_UNIT_SYMBOL_INVALID", "MEASUREMENT_UNIT_NAME_TAKEN",
                "MEASUREMENT_UNIT_SYMBOL_TAKEN", "MEASUREMENT_UNIT_IN_USE", "INTERNAL_ERROR");
    }

    @Test
    @DisplayName("NFR-UX-001: the OpenAPI contract lists exactly the error codes of the backend")
    void contractListsEveryCode() throws IOException {
        List<String> backend = Arrays.stream(ErrorCode.values()).map(ErrorCode::name).toList();

        assertThat(contractCodes()).containsExactlyElementsOf(backend);
    }

    @SuppressWarnings("unchecked")
    private static List<String> contractCodes() throws IOException {
        try (Reader reader = Files.newBufferedReader(OPENAPI, StandardCharsets.UTF_8)) {
            Map<String, Object> document = new Yaml().load(reader);
            Map<String, Object> components = (Map<String, Object>) document.get("components");
            Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
            Map<String, Object> errorCode = (Map<String, Object>) schemas.get("ErrorCode");
            return (List<String>) errorCode.get("enum");
        }
    }
}
