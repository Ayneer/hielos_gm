package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.drivenadapter.log.access.LogMailSenderAdapter;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import co.hielosgm.model.access.value.MailMessageValue;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * FR-ACC-002: a password link serves once and only within 30 minutes, is stored only by its hash, and
 * creates or resets a password that the database never keeps in plain text. A user who forgot the
 * password, or whose first link expired, asks for a new one.
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}), whose
 * administrator waits to create the password with the link of FR-ACC-009, and calls the API over HTTP.
 * The emails go to the log, where the test reads the links.
 */
@ExtendWith(OutputCaptureExtension.class)
class PasswordResetTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final Pattern RESET_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/reset-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String RESET = "/api/v1/auth/password-reset";
    private static final String RECOVERY = "/api/v1/auth/password-recovery";
    private static final String EMAIL = "admin@hielosgm.co";
    private static final String PASSWORD = "Hielo#2026 frío";
    private static final List<String> TABLES = List.of("organization.organization", "access.users", "access.role",
            "access.user_site_role", "access.password_reset_token", "audit.audit_log");

    private FreshInstallation installation;
    private ConfigurableApplicationContext application;
    private WebTestClient client;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_acc_002");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-ACC-002: a valid link creates the password, stores only its Argon2id hash and activates the user")
    void validLinkCreatesPassword(CapturedOutput output) throws SQLException {
        start();
        String token = lastToken(CREATE_LINK, output);

        reset(token, PASSWORD).expectStatus().isNoContent().expectBody().isEmpty();

        Map<String, Object> user = installation.single("SELECT password_hash, status FROM access.users");
        assertThat(user).containsEntry("status", "ACTIVE");
        assertThat((String) user.get("password_hash")).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(installation.single("SELECT used_at FROM access.password_reset_token").get("used_at")).isNotNull();
        assertThat(installation.dump(TABLES)).doesNotContain(PASSWORD).doesNotContain(token);
        assertThat(output.getOut()).doesNotContain(PASSWORD);
    }

    @Test
    @DisplayName("FR-ACC-002: creating the first password is audited as a change of state by the user")
    void activationIsAudited(CapturedOutput output) throws SQLException {
        start();

        reset(lastToken(CREATE_LINK, output), PASSWORD).expectStatus().isNoContent();

        Map<String, Object> event = installation.single("SELECT entity_id, previous_value::text AS previous,"
                + " new_value::text AS changed, created_by::text AS actor FROM audit.audit_log"
                + " WHERE action = 'access.reset-password'");
        String userId = (String) installation.single("SELECT id::text AS id FROM access.users").get("id");
        assertThat(event).containsEntry("entity_id", userId).containsEntry("actor", userId)
                .containsEntry("previous", "{\"status\": \"PENDING_PASSWORD\"}")
                .containsEntry("changed", "{\"status\": \"ACTIVE\"}");
    }

    @Test
    @DisplayName("FR-ACC-002: a used link does not serve again and answers PASSWORD_LINK_INVALID")
    void usedLinkDoesNotServe(CapturedOutput output) throws SQLException {
        start();
        String token = lastToken(CREATE_LINK, output);
        reset(token, PASSWORD).expectStatus().isNoContent();
        Object firstHash = installation.single("SELECT password_hash FROM access.users").get("password_hash");

        expectProblem(reset(token, "Otra#Clave9"), "PASSWORD_LINK_INVALID", "Enlace no válido");

        assertThat(installation.single("SELECT password_hash FROM access.users"))
                .containsEntry("password_hash", firstHash);
    }

    @Test
    @DisplayName("FR-ACC-002: an expired link does not serve, answers PASSWORD_LINK_EXPIRED and changes nothing")
    void expiredLinkDoesNotServe(CapturedOutput output) throws SQLException {
        start();
        String token = lastToken(CREATE_LINK, output);
        installation.execute("UPDATE access.password_reset_token SET expires_at = now() - interval '1 second'");

        expectProblem(reset(token, PASSWORD), "PASSWORD_LINK_EXPIRED", "Enlace vencido");

        assertThat(installation.single("SELECT password_hash, status FROM access.users"))
                .containsEntry("password_hash", null).containsEntry("status", "PENDING_PASSWORD");
        assertThat(installation.single("SELECT used_at FROM access.password_reset_token"))
                .containsEntry("used_at", null);
    }

    @Test
    @DisplayName("FR-ACC-002: a link that does not exist answers PASSWORD_LINK_INVALID")
    void unknownLinkDoesNotServe() throws SQLException {
        start();

        expectProblem(reset("q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw", PASSWORD), "PASSWORD_LINK_INVALID",
                "Enlace no válido");
        expectProblem(reset("not-a-token", PASSWORD), "PASSWORD_LINK_INVALID", "Enlace no válido");

        assertThat(installation.single("SELECT status FROM access.users")).containsEntry("status", "PENDING_PASSWORD");
    }

    @Test
    @DisplayName("FR-ACC-002: a weak password answers PASSWORD_TOO_WEAK and the link still serves")
    void weakPasswordKeepsLink(CapturedOutput output) throws SQLException {
        start();
        String token = lastToken(CREATE_LINK, output);

        expectProblem(reset(token, "hielo2026"), "PASSWORD_TOO_WEAK", "Contraseña insegura");
        assertThat(installation.single("SELECT used_at FROM access.password_reset_token"))
                .containsEntry("used_at", null);

        reset(token, PASSWORD).expectStatus().isNoContent();
    }

    @Test
    @DisplayName("FR-ACC-002: of two uses of the same link at the same time, only one sets the password")
    void concurrentUseServesOnce(CapturedOutput output) throws SQLException {
        start();
        String token = lastToken(CREATE_LINK, output);
        String body = resetBody(token, PASSWORD);
        // Jackson builds the reader of a body type once, under a short lock that BlockHound would report
        // if the first two requests of the application arrived together; a first request builds it.
        expectProblem(reset("not-a-token", PASSWORD), "PASSWORD_LINK_INVALID", "Enlace no válido");

        List<Integer> statuses = Mono.zip(status(body), status(body), List::of).block(Duration.ofSeconds(30));

        assertThat(statuses).containsExactlyInAnyOrder(204, 400);
        assertThat(installation.single("SELECT count(*) AS total FROM audit.audit_log"
                + " WHERE action = 'access.reset-password'")).containsEntry("total", 1L);
    }

    @Test
    @DisplayName("FR-ACC-002: the administrator whose first link expired asks for a new one and creates the password")
    void expiredAdministratorRecovers(CapturedOutput output) throws SQLException {
        start();
        String firstToken = lastToken(CREATE_LINK, output);
        installation.execute("UPDATE access.password_reset_token SET expires_at = now() - interval '1 second'");

        recover(" Admin@HielosGM.co ").expectStatus().isAccepted().expectBody().isEmpty();

        String mailLog = output.getOut();
        assertThat(mailLog).contains("To: " + EMAIL)
                .contains("Subject: Restablece tu contraseña de Hielos G&M");
        String sentToken = lastToken(RESET_LINK, output);
        Map<String, Object> link = installation.single("SELECT expires_at, used_at FROM access.password_reset_token"
                + " WHERE token_hash = '" + FreshInstallation.sha256(sentToken) + "'");
        assertThat(link).containsEntry("used_at", null);
        assertThat(Duration.between(OffsetDateTime.now(), (OffsetDateTime) link.get("expires_at")))
                .isBetween(Duration.ofMinutes(29), Duration.ofMinutes(30));
        expectProblem(reset(firstToken, PASSWORD), "PASSWORD_LINK_EXPIRED", "Enlace vencido");

        reset(sentToken, PASSWORD).expectStatus().isNoContent();

        assertThat(installation.single("SELECT status FROM access.users")).containsEntry("status", "ACTIVE");
        assertThat(installation.dump(TABLES)).doesNotContain(sentToken);
    }

    @Test
    @DisplayName("FR-ACC-002: a new link revokes the unused ones: only the last link sent serves")
    void newLinkRevokesOldOnes(CapturedOutput output) throws SQLException {
        start();
        String firstToken = lastToken(CREATE_LINK, output);

        recover(EMAIL).expectStatus().isAccepted();

        expectProblem(reset(firstToken, PASSWORD), "PASSWORD_LINK_EXPIRED", "Enlace vencido");
        reset(lastToken(RESET_LINK, output), PASSWORD).expectStatus().isNoContent();
    }

    @Test
    @DisplayName("FR-ACC-002: an active user resets the password with a new link and stays active")
    void activeUserResetsPassword(CapturedOutput output) throws SQLException {
        start();
        reset(lastToken(CREATE_LINK, output), PASSWORD).expectStatus().isNoContent();
        Object firstHash = installation.single("SELECT password_hash FROM access.users").get("password_hash");

        recover(EMAIL).expectStatus().isAccepted();
        reset(lastToken(RESET_LINK, output), "Nueva#Clave7").expectStatus().isNoContent();

        Map<String, Object> user = installation.single("SELECT password_hash, status FROM access.users");
        assertThat(user).containsEntry("status", "ACTIVE");
        assertThat(user.get("password_hash")).isNotEqualTo(firstHash);
        assertThat(installation.single("SELECT count(*) AS total FROM audit.audit_log"
                + " WHERE action = 'access.reset-password'")).containsEntry("total", 1L);
    }

    @Test
    @DisplayName("FR-ACC-002: an email without account answers the same 202 and sends no link")
    void unknownEmailAnswersTheSame(CapturedOutput output) throws SQLException {
        start();

        recover("nadie@hielosgm.co").expectStatus().isAccepted().expectBody().isEmpty();

        assertThat(RESET_LINK.matcher(output.getOut()).find()).isFalse();
        assertThat(installation.single("SELECT count(*) AS total FROM access.password_reset_token"))
                .containsEntry("total", 1L);
    }

    @Test
    @DisplayName("FR-ACC-002: a request without a valid email or without body answers INVALID_REQUEST")
    void malformedRecoveryIsRejected() throws SQLException {
        start();

        expectProblem(recover("admin"), "INVALID_REQUEST", "Solicitud inválida");
        expectProblem(client.post().uri(RECOVERY).contentType(MediaType.APPLICATION_JSON).exchange(),
                "INVALID_REQUEST", "Solicitud inválida");
        expectProblem(client.post().uri(RESET).contentType(MediaType.APPLICATION_JSON).bodyValue("{").exchange(),
                "INVALID_REQUEST", "Solicitud inválida");
    }

    @Test
    @DisplayName("FR-ACC-002: if the recovery email fails, the request fails and the previous link is kept")
    void failedRecoveryEmailKeepsNothing(CapturedOutput output) throws SQLException {
        start(FailingRecoveryMailConfiguration.class);
        String firstToken = lastToken(CREATE_LINK, output);

        expectProblem(recover(EMAIL), "INTERNAL_ERROR", "Error inesperado");

        assertThat(installation.single("SELECT count(*) AS total FROM access.password_reset_token"))
                .containsEntry("total", 1L);
        reset(firstToken, PASSWORD).expectStatus().isNoContent();
    }

    /**
     * Replaces the mail sender with one that fails for the recovery email, as a mail service that goes
     * down after the installation.
     */
    @Configuration(proxyBeanMethods = false)
    static class FailingRecoveryMailConfiguration {

        @Bean
        @Primary
        MailSenderService failingRecoveryMailSender() {
            MailSenderService logMailSenderService = new LogMailSenderAdapter();
            return (MailMessageValue message) -> MailMessageValue.RESET_PASSWORD_SUBJECT.equals(message.subject())
                    ? Mono.error(new IllegalStateException("mail server down"))
                    : logMailSenderService.send(message);
        }
    }

    private void start(Class<?>... extraSources) {
        application = installation.start("Ana Gómez", EMAIL, extraSources);
        String port = application.getEnvironment().getProperty("local.server.port");
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(30)).build();
    }

    private WebTestClient.ResponseSpec reset(String token, String password) {
        return client.post().uri(RESET).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(resetBody(token, password)).exchange();
    }

    private WebTestClient.ResponseSpec recover(String email) {
        return client.post().uri(RECOVERY).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + email + "\"}").exchange();
    }

    private Mono<Integer> status(String body) {
        return Mono.fromCallable(() -> client.post().uri(RESET).contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body).exchange().returnResult(Void.class).getStatus().value())
                .subscribeOn(Schedulers.boundedElastic());
    }

    private static String resetBody(String token, String password) {
        return "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}";
    }

    private static void expectProblem(WebTestClient.ResponseSpec response, String code, String title) {
        int status = "INTERNAL_ERROR".equals(code) ? 500 : 400;
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo(code)
                .jsonPath("$.status").isEqualTo(status)
                .jsonPath("$.title").isEqualTo(title);
    }

    private static String lastToken(Pattern link, CapturedOutput output) {
        Matcher matcher = link.matcher(output.getOut());
        String token = null;
        while (matcher.find()) {
            token = matcher.group(1);
        }
        assertThat(token).as("a link in the log of the email").isNotNull();
        return token;
    }
}
