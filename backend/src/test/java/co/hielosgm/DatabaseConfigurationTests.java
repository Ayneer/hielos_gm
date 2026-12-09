package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR-DATA-002: the database connection comes from DB_URL, DB_USER and DB_PASSWORD, and the local
 * profile defaults match the PostgreSQL of {@code compose.yaml} (ADR-001, section 5).
 */
class DatabaseConfigurationTests {

    private static final Path COMPOSE = Path.of("..", "compose.yaml");

    @Test
    @DisplayName("NFR-DATA-002: R2DBC and Flyway read the same database variables")
    void readsDatabaseVariables() throws IOException {
        Map<String, Object> spring = section(resource("application.yml"), "spring");

        assertThat(section(spring, "r2dbc")).containsEntry("url", "r2dbc:postgresql:${DB_URL}")
                .containsEntry("username", "${DB_USER}").containsEntry("password", "${DB_PASSWORD}");
        assertThat(section(spring, "flyway")).containsEntry("url", "jdbc:postgresql:${DB_URL}")
                .containsEntry("user", "${DB_USER}").containsEntry("password", "${DB_PASSWORD}");
    }

    @Test
    @DisplayName("NFR-DATA-002: the local profile defaults match the PostgreSQL of compose.yaml")
    void localDefaultsMatchCompose() throws IOException {
        Map<String, Object> postgres = section(section(read(Files.newInputStream(COMPOSE)), "services"), "postgres");
        Map<String, Object> variables = section(postgres, "environment");
        String address = "//localhost:" + String.valueOf(postgres.get("ports")).replaceAll("\\D*(\\d+):.*", "$1")
                + "/" + variables.get("POSTGRES_DB");
        Map<String, Object> spring = section(resource("application-local.yml"), "spring");
        MockEnvironment withoutVariables = new MockEnvironment();

        assertThat(withoutVariables.resolvePlaceholders(String.valueOf(section(spring, "r2dbc").get("url"))))
                .isEqualTo("r2dbc:postgresql:" + address);
        assertThat(withoutVariables.resolvePlaceholders(String.valueOf(section(spring, "flyway").get("url"))))
                .isEqualTo("jdbc:postgresql:" + address);
        for (String connection : new String[] {"r2dbc", "flyway"}) {
            Map<String, Object> settings = section(spring, connection);
            assertThat(withoutVariables.resolvePlaceholders(String.valueOf(settings.get("password"))))
                    .isEqualTo(variables.get("POSTGRES_PASSWORD"));
            assertThat(withoutVariables.resolvePlaceholders(String.valueOf(
                    settings.getOrDefault("username", settings.get("user")))))
                    .isEqualTo(variables.get("POSTGRES_USER"));
        }
    }

    @Test
    @DisplayName("NFR-DATA-002: the variables take precedence over the local profile defaults")
    void variablesOverrideLocalDefaults() throws IOException {
        Map<String, Object> r2dbc = section(section(resource("application-local.yml"), "spring"), "r2dbc");
        MockEnvironment environment = new MockEnvironment()
                .withProperty("DB_URL", "//db.example:6543/other")
                .withProperty("DB_USER", "someone")
                .withProperty("DB_PASSWORD", "secret");

        assertThat(environment.resolvePlaceholders(String.valueOf(r2dbc.get("url"))))
                .isEqualTo("r2dbc:postgresql://db.example:6543/other");
        assertThat(environment.resolvePlaceholders(String.valueOf(r2dbc.get("username")))).isEqualTo("someone");
        assertThat(environment.resolvePlaceholders(String.valueOf(r2dbc.get("password")))).isEqualTo("secret");
    }

    private static Map<String, Object> resource(String name) throws IOException {
        return read(DatabaseConfigurationTests.class.getClassLoader().getResourceAsStream(name));
    }

    private static Map<String, Object> read(InputStream input) throws IOException {
        try (input) {
            return new Yaml().load(input);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> section(Map<String, Object> parent, String key) {
        return (Map<String, Object>) parent.get(key);
    }
}
