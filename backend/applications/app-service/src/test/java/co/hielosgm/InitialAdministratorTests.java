package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: a new installation starts with an administrator who has a name and an email but no
 * password, and who gets a link to create it by email; access stays blocked until then.
 *
 * <p>Each test starts the whole application, as {@code java -jar} would, on its own empty database
 * of the shared PostgreSQL container, so every start is a real new installation. In the tests the
 * email goes to the log ({@code app.mail.mode=log}), where the test reads the link.
 */
@ExtendWith(OutputCaptureExtension.class)
class InitialAdministratorTests {

    private static final Pattern LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String NAME = "Ana Gómez";
    private static final String EMAIL = "Admin@HielosGM.co";

    private String database;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        database = "fr_acc_009_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = connect("postgres"); Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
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
        try (Connection connection = connect(database); Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute("UPDATE access.users SET status = 'ACTIVE'"))
                    .isInstanceOf(SQLException.class).hasMessageContaining("users_password_status_ck");
        }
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
        assertThat(stored.get("token_hash")).isEqualTo(sha256(token)).isNotEqualTo(token);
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
        for (String table : List.of("organization.organization", "access.users", "access.role",
                "access.user_site_role", "access.password_reset_token", "audit.audit_log")) {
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

        for (String table : List.of("organization.organization", "access.users", "access.role",
                "access.user_site_role", "access.password_reset_token", "audit.audit_log")) {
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

    /**
     * Keeps the test classes out of the component scan of the started application, as Spring Boot
     * does for its own tests: the started application must not connect to the shared test database.
     */
    static final class TestClassesExcludeFilter extends TypeExcludeFilter {

        @Override
        public boolean match(MetadataReader reader, MetadataReaderFactory factory) {
            return reader.getAnnotationMetadata().hasAnnotation(TestConfiguration.class.getName())
                    || reader.getClassMetadata().getClassName().contains("Tests");
        }
    }

    private ConfigurableApplicationContext start(String name, String email, Class<?>... extraSources) {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        List<Class<?>> sources = new ArrayList<>(List.of(MainApplication.class));
        sources.addAll(List.of(extraSources));
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .initializers(context -> context.getBeanFactory()
                        .registerSingleton("testClassesExcludeFilter", new TestClassesExcludeFilter()))
                .run("--server.port=0",
                        "--DB_URL=//" + container.getHost() + ":" + container.getFirstMappedPort() + "/" + database,
                        "--DB_USER=" + container.getUsername(), "--DB_PASSWORD=" + container.getPassword(),
                        "--INITIAL_ADMIN_NAME=" + name, "--INITIAL_ADMIN_EMAIL=" + email,
                        "--APP_PUBLIC_URL=https://app.hielosgm.test/", "--MAIL_MODE=log");
    }

    private static int links(String log) {
        int count = 0;
        Matcher link = LINK.matcher(log);
        while (link.find()) {
            count++;
        }
        return count;
    }

    private static String sha256(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Every text value of the tables of the provisioning, to look for a secret in them. */
    private String dump() throws SQLException {
        StringBuilder text = new StringBuilder();
        for (String table : List.of("organization.organization", "access.users", "access.role",
                "access.user_site_role", "access.password_reset_token", "audit.audit_log")) {
            rows("SELECT * FROM " + table).forEach(row -> text.append(row.values()).append('\n'));
        }
        return text.toString();
    }

    private Map<String, Object> single(String query) throws SQLException {
        List<Map<String, Object>> rows = rows(query);
        assertThat(rows).as(query).hasSize(1);
        return rows.getFirst();
    }

    private List<Map<String, Object>> rows(String query) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection connection = connect(database); Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(query)) {
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int column = 1; column <= result.getMetaData().getColumnCount(); column++) {
                    Object value = result.getObject(column);
                    if (value instanceof java.sql.Timestamp) {
                        value = result.getObject(column, OffsetDateTime.class);
                    }
                    row.put(result.getMetaData().getColumnLabel(column), value);
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static Connection connect(String name) throws SQLException {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        String url = "jdbc:postgresql://" + container.getHost() + ":" + container.getFirstMappedPort() + "/" + name;
        return DriverManager.getConnection(url, container.getUsername(), container.getPassword());
    }
}
