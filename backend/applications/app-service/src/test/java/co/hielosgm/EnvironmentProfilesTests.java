package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.yaml.snakeyaml.Yaml;

/**
 * FR-ACC-009: the three environments dev, qa and pdn. Only dev has defaults, and only pdn may send
 * real emails (ADR-001, sections 5 and 6).
 */
class EnvironmentProfilesTests {

    @Test
    @DisplayName("FR-ACC-009: without a profile, the administrator, the address and the mail mode come from variables")
    void baseReadsVariables() throws IOException {
        Map<String, Object> app = section(resource("application.yml"), "app");

        assertThat(app).containsEntry("public-url", "${APP_PUBLIC_URL:}");
        assertThat(section(app, "initial-administrator")).containsEntry("name", "${INITIAL_ADMIN_NAME:}")
                .containsEntry("email", "${INITIAL_ADMIN_EMAIL:}");
        assertThat(section(app, "mail")).containsEntry("mode", "${MAIL_MODE:}");
    }

    @Test
    @DisplayName("FR-ACC-009: dev never sends emails and has defaults for the team")
    void devDefaults() throws IOException {
        Map<String, Object> app = section(resource("application-dev.yml"), "app");
        MockEnvironment withoutVariables = new MockEnvironment();

        assertThat(section(app, "mail")).containsEntry("mode", "log");
        assertThat(withoutVariables.resolvePlaceholders(String.valueOf(app.get("public-url"))))
                .isEqualTo("http://localhost:4200");
        Map<String, Object> administrator = section(app, "initial-administrator");
        assertThat(withoutVariables.resolvePlaceholders(String.valueOf(administrator.get("name"))))
                .isEqualTo("Administrador local");
        assertThat(withoutVariables.resolvePlaceholders(String.valueOf(administrator.get("email"))))
                .isEqualTo("admin@hielosgm.local");
    }

    @Test
    @DisplayName("FR-ACC-009: dev takes the administrator from the variables when they are set")
    void devVariablesOverrideDefaults() throws IOException {
        Map<String, Object> app = section(resource("application-dev.yml"), "app");
        MockEnvironment environment = new MockEnvironment().withProperty("INITIAL_ADMIN_EMAIL", "ana@hielosgm.co");

        assertThat(environment.resolvePlaceholders(String.valueOf(section(app, "initial-administrator").get("email"))))
                .isEqualTo("ana@hielosgm.co");
    }

    @Test
    @DisplayName("FR-ACC-009: qa writes the emails to the log until a mail service is configured")
    void qaWritesEmailsToTheLog() throws IOException {
        Map<String, Object> qa = resource("application-qa.yml");

        assertThat(section(section(qa, "app"), "mail")).containsEntry("mode", "${MAIL_MODE:log}");
    }

    @Test
    @DisplayName("FR-ACC-009: pdn always sends real emails")
    void pdnSendsRealEmails() throws IOException {
        Map<String, Object> pdn = resource("application-pdn.yml");

        assertThat(section(section(pdn, "app"), "mail")).containsEntry("mode", "smtp");
    }

    @ParameterizedTest(name = "FR-ACC-009: {0} has no defaults for the database or the administrator")
    @ValueSource(strings = {"application-qa.yml", "application-pdn.yml"})
    @DisplayName("FR-ACC-009: qa and pdn take the database and the administrator only from variables")
    void qaAndPdnHaveNoDefaults(String file) throws IOException {
        Map<String, Object> profile = resource(file);

        assertThat(profile).doesNotContainKey("spring");
        assertThat(section(profile, "app")).containsOnlyKeys("mail");
    }

    private static Map<String, Object> resource(String name) throws IOException {
        try (InputStream input = EnvironmentProfilesTests.class.getClassLoader().getResourceAsStream(name)) {
            assertThat(input).as(name).isNotNull();
            return new Yaml().load(input);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> section(Map<String, Object> parent, String key) {
        return (Map<String, Object>) parent.get(key);
    }
}
