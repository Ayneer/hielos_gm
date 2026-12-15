package co.hielosgm.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR-DATA-003: the OpenAPI contract describes the header Idempotency-Key that the operations that
 * create effects require.
 */
class IdempotencyContractTests {

    private static final Path OPENAPI = Path.of("..", "docs", "openapi", "hielos-gm.yaml");

    @Test
    @DisplayName("NFR-DATA-003: the contract has a required header Idempotency-Key with a UUID")
    @SuppressWarnings("unchecked")
    void contractDescribesTheHeader() throws IOException {
        Map<String, Object> parameter = parameter("IdempotencyKey");

        assertThat(parameter).containsEntry("name", IdempotencyKeyValue.HEADER)
                .containsEntry("in", "header")
                .containsEntry("required", true);
        assertThat((Map<String, Object>) parameter.get("schema"))
                .containsEntry("type", "string")
                .containsEntry("format", "uuid");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parameter(String name) throws IOException {
        try (Reader reader = Files.newBufferedReader(OPENAPI, StandardCharsets.UTF_8)) {
            Map<String, Object> document = new Yaml().load(reader);
            Map<String, Object> components = (Map<String, Object>) document.get("components");
            Map<String, Object> parameters = (Map<String, Object>) components.getOrDefault("parameters", Map.of());
            return (Map<String, Object>) parameters.getOrDefault(name, Map.of());
        }
    }
}
