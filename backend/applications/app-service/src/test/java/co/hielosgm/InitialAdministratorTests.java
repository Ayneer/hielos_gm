package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: a new installation starts with an administrator who has a name and an email but no
 * password, and who gets a link to create it by email; access stays blocked until then.
 *
 * <p>Each test starts the whole application, as {@code java -jar} would, on its own empty database
 * of the shared PostgreSQL container ({@link FreshInstallation}), so every start is a real new
 * installation. In the tests the
 * email goes to the log ({@code app.mail.mode=log}), where the test reads the link.
 */
@ExtendWith(OutputCaptureExtension.class)
class InitialAdministratorTests {

    private static final Pattern LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String NAME = "Ana Gómez";
    private static final String EMAIL = "Admin@HielosGM.co";

    private static final List<String> TABLES = List.of("organization.organization", "access.users", "access.role",
            "access.user_site_role", "access.password_reset_token", "audit.audit_log");

    private FreshInstallation installation;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_acc_009");
    }

    @Test
    @DisplayName("FR-ACC-009: a new installation has an administrator with name, email and role ADMINISTRATOR")
    void newInstallationHasAdministrator() throws SQLException {
        start(NAME, EMAIL).close();

        assertThat(rows("SELECT name, status FROM organization.organization")).singleElement()
                .satisfies(row -> assertThat(row).containsEntry("name", null).containsEntry("status", "ACTIVE"));
        Map<String, Object> user =
                single("SELECT id, organization_id, name, email, password_hash, status FROM access.users");
        assertThat(user).containsEntry("name", NAME).containsEntry("email", "admin@hielosgm.co")
                .containsEntry("organization_id", single("SELECT id FROM organization.organization").get("id"));
        assertThat(rows("SELECT r.name, r.scope, a.site_id, a.status FROM access.user_site_role a"
                + " JOIN access.role r ON r.id = a.role_id WHERE a.user_id = '" + user.get("id") + "'"))
                .singleElement().satisfies(role -> assertThat(role).containsEntry("name", "ADMINISTRATOR")
                        .containsEntry("scope", "ORGANIZATION").containsEntry("site_id", null)
                        .containsEntry("status", "ACTIVE"));
    }

    @Test
    @DisplayName("FR-ACC-009: access is blocked without password: the administrator has none and waits to create it")
    void accessIsBlockedWithoutPassword() throws SQLException {
        start(NAME, EMAIL).close();

        assertThat(single("SELECT password_hash, status FROM access.users"))
                .containsEntry("password_hash", null).containsEntry("status", "PENDING_PASSWORD");
        assertThatThrownBy(() -> installation.execute("UPDATE access.users SET status = 'ACTIVE'"))
                .isInstanceOf(SQLException.class).hasMessageContaining("users_password_status_ck");
    }

    @Test
    @DisplayName("FR-ACC-009: the link to create the password is sent to the email and its token is stored by hash")
    void linkIsSentAndStoredByHash(CapturedOutput output) throws SQLException {
        start(NAME, EMAIL).close();

        String log = output.getOut();
        Matcher link = LINK.matcher(log);
        assertThat(link.find()).as("the link in the log of the email").isTrue();
        String token = link.group(1);
        assertThat(log).contains("To: admin@hielosgm.co").contains("Subject: Crea tu contraseña de Hielos G&M");
        Map<String, Object> stored = single("SELECT t.user_id, t.token_hash, t.expires_at, t.used_at, u.created_at"
                + " FROM access.password_reset_token t JOIN access.users u ON u.id = t.user_id");
        assertThat(stored.get("token_hash")).isEqualTo(FreshInstallation.sha256(token)).isNotEqualTo(token);
        assertThat(stored.get("used_at")).isNull();
        OffsetDateTime createdAt = (OffsetDateTime) stored.get("created_at");
        assertThat(Duration.between(createdAt, (OffsetDateTime) stored.get("expires_at")))
                .isEqualTo(Duration.ofMinutes(30));
        assertThat(dump()).doesNotContain(token);
    }

    @Test
    @DisplayName("FR-ACC-009: the provisioning is audited by the system actor, without the email or the token")
    void provisioningIsAudited() throws SQLException {
        start(NAME, EMAIL).close();

        Map<String, Object> event = single("SELECT entity_type, entity_id, action, previous_value::text AS previous,"
                + " new_value::text AS changed, created_by FROM audit.audit_log");
        assertThat(event).containsEntry("entity_type", "user")
                .containsEntry("entity_id", single("SELECT id::text AS id FROM access.users").get("id"))
                .containsEntry("action", "access.provision-initial-administrator")
                .containsEntry("previous", "{}")
                .containsEntry("changed", "{\"role\": \"ADMINISTRATOR\", \"status\": \"PENDING_PASSWORD\"}")
                .containsEntry("created_by", new UUID(0L, 0L));
    }

    @Test
    @DisplayName("FR-ACC-009: a second start keeps the administrator and sends no other link")
    void secondStartChangesNothing(CapturedOutput output) throws SQLException {
        start(NAME, EMAIL).close();
        int linksAfterFirstStart = links(output.getOut());

        start("", "").close();

        assertThat(links(output.getOut())).isEqualTo(linksAfterFirstStart).isEqualTo(1);
        for (String table : TABLES) {
            assertThat(single("SELECT count(*) AS total FROM " + table)).as(table).containsEntry("total", 1L);
        }
    }

    @Test
    @DisplayName("FR-ACC-009: a new installation without the name or email of the administrator does not start")
    void newInstallationWithoutDataDoesNotStart() throws SQLException {
        assertThatThrownBy(() -> start("", EMAIL))
                .hasStackTraceContaining("INITIAL_ADMIN_NAME")
                .hasStackTraceContaining("A name is required");
        assertThatThrownBy(() -> start(NAME, "admin"))
                .hasStackTraceContaining("INITIAL_ADMIN_EMAIL")
                .hasStackTraceContaining("name@domain.tld");

        assertThat(single("SELECT count(*) AS total FROM access.users")).containsEntry("total", 0L);
    }

    @Test
    @DisplayName("FR-ACC-009: if the email fails, nothing of the provisioning is kept")
    void failedEmailKeepsNothing() throws SQLException {
        assertThatThrownBy(() -> start(NAME, EMAIL, FailingMailConfiguration.class))
                .hasStackTraceContaining("mail server down");

        for (String table : TABLES) {
            assertThat(single("SELECT count(*) AS total FROM " + table)).as(table).containsEntry("total", 0L);
        }
    }

    /**
     * Replaces the mail sender with one that always fails, as a mail service that is down.
     */
    @Configuration(proxyBeanMethods = false)
    static class FailingMailConfiguration {

        @Bean
        @Primary
        MailSenderService failingMailSender() {
            return (MailMessageValue message) -> Mono.error(new IllegalStateException("mail server down"));
        }
    }

    private ConfigurableApplicationContext start(String name, String email, Class<?>... extraSources) {
        return installation.start(name, email, extraSources);
    }

    private static int links(String log) {
        int count = 0;
        Matcher link = LINK.matcher(log);
        while (link.find()) {
            count++;
        }
        return count;
    }

    /** Every text value of the tables of the provisioning, to look for a secret in them. */
    private String dump() throws SQLException {
        return installation.dump(TABLES);
    }

    private Map<String, Object> single(String query) throws SQLException {
        return installation.single(query);
    }

    private List<Map<String, Object>> rows(String query) throws SQLException {
        return installation.rows(query);
    }
}
