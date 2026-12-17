package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * FR-ACC-003: the session works for 24 hours; once it expires or is closed its token no longer works,
 * and resetting the password closes every open session of the user (ADR-009).
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}). The
 * administrator creates the password with the link of FR-ACC-009, read from the log, signs in over
 * HTTP and sends the token back in the cookie, as a browser does.
 */
@ExtendWith(OutputCaptureExtension.class)
class SessionLifecycleTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final Pattern RECOVERY_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/reset-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String SIGN_IN = "/api/v1/auth/login";
    private static final String SIGN_OUT = "/api/v1/auth/logout";
    private static final String CURRENT_SESSION = "/api/v1/auth/session";
    private static final String RECOVERY = "/api/v1/auth/password-recovery";
    private static final String RESET = "/api/v1/auth/password-reset";
    private static final String COOKIE = "HGM_SESSION";
    private static final String EMAIL = "admin@hielosgm.co";
    private static final String PASSWORD = "Hielo#2026 frío";
    private static final List<String> TABLES = List.of("access.users", "access.session", "audit.audit_log");

    private FreshInstallation installation;
    private ConfigurableApplicationContext application;
    private WebTestClient client;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_acc_003");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-ACC-003: a session in force gives the user, the roles and the expiry, also after reloading")
    void sessionInForceWorks(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        String token = signIn();

        for (int reload = 0; reload < 2; reload++) {
            byte[] body = currentSession(token)
                    .expectStatus().isOk()
                    .expectHeader().contentType(MediaType.APPLICATION_JSON)
                    .expectCookie().doesNotExist(COOKIE)
                    .expectBody()
                    .jsonPath("$.data.user.name").isEqualTo("Ana Gómez")
                    .jsonPath("$.data.user.email").isEqualTo(EMAIL)
                    .jsonPath("$.data.roles[0].name").isEqualTo("ADMINISTRATOR")
                    .jsonPath("$.data.roles[0].scope").isEqualTo("ORGANIZATION")
                    .jsonPath("$.data.expiresAt").value(String.class,
                            expiresAt -> assertThat(expiresAt).endsWith("-05:00"))
                    .returnResult().getResponseBody();
            assertThat(new String(body)).doesNotContain(token).doesNotContain("argon2");
        }
        Map<String, Object> session =
                installation.single("SELECT created_at, expires_at, revoked_at FROM access.session");
        assertThat(session).containsEntry("revoked_at", null);
        assertThat(Duration.between((OffsetDateTime) session.get("created_at"),
                (OffsetDateTime) session.get("expires_at"))).isEqualTo(Duration.ofHours(24));
        assertThat(output.getOut()).doesNotContain(token);
    }

    @Test
    @DisplayName("FR-ACC-003: an expired session no longer works and answers 401 SESSION_INVALID")
    void expiredSessionIsRejected(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        String token = signIn();
        installation.execute("UPDATE access.session SET created_at = now() - interval '24 hours 1 second',"
                + " expires_at = now() - interval '1 second'");

        expectSessionInvalid(currentSession(token));
    }

    @Test
    @DisplayName("FR-ACC-003: signing out closes the session, clears the cookie and the token no longer works")
    void closedSessionIsRejected(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        String token = signIn();
        String other = signIn();

        signOut(token)
                .expectStatus().isNoContent()
                .expectCookie().maxAge(COOKIE, Duration.ZERO)
                .expectCookie().httpOnly(COOKIE, true)
                .expectCookie().path(COOKIE, "/api")
                .expectBody().isEmpty();

        expectSessionInvalid(currentSession(token));
        currentSession(other).expectStatus().isOk();
        assertThat(installation.single("SELECT revoked_at FROM access.session WHERE token_hash = '"
                + FreshInstallation.sha256(token) + "'").get("revoked_at")).isNotNull();
        assertThat(installation.single("SELECT revoked_at FROM access.session WHERE token_hash = '"
                + FreshInstallation.sha256(other) + "'")).containsEntry("revoked_at", null);
    }

    @Test
    @DisplayName("FR-ACC-003: signing out again, with an unknown token or without cookie, answers 204 and changes"
            + " nothing")
    void signOutAlwaysAnswersNoContent(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        String token = signIn();
        signOut(token).expectStatus().isNoContent();
        Object closedAt = installation.single("SELECT revoked_at FROM access.session").get("revoked_at");

        signOut(token).expectStatus().isNoContent().expectCookie().maxAge(COOKIE, Duration.ZERO);
        signOut("q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw").expectStatus().isNoContent();
        client.post().uri(SIGN_OUT).exchange().expectStatus().isNoContent()
                .expectCookie().maxAge(COOKIE, Duration.ZERO);

        assertThat(installation.single("SELECT revoked_at FROM access.session")).containsEntry("revoked_at", closedAt);
    }

    @Test
    @DisplayName("FR-ACC-003: without cookie, or with a token that has no session, there is no session")
    void missingOrUnknownTokenIsRejected(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        signIn();

        expectSessionInvalid(client.get().uri(CURRENT_SESSION).exchange());
        expectSessionInvalid(currentSession("q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw"));
        expectSessionInvalid(currentSession("not-a-token"));
    }

    @Test
    @DisplayName("FR-ACC-003: a route of the API that is not public needs a session before anything else")
    void otherRoutesNeedSession() {
        start();

        expectSessionInvalid(client.get().uri("/api/v1/sales").exchange());
    }

    @Test
    @DisplayName("FR-ACC-003: resetting the password closes every open session of the user")
    void passwordResetClosesSessions(CapturedOutput output) throws SQLException {
        startWithPassword(output);
        String first = signIn();
        String second = signIn();

        client.post().uri(RECOVERY).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + EMAIL + "\"}").exchange()
                .expectStatus().isAccepted();
        Matcher matcher = RECOVERY_LINK.matcher(output.getOut());
        assertThat(matcher.find()).as("the recovery link in the log").isTrue();
        client.post().uri(RESET).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"token\":\"" + matcher.group(1) + "\",\"password\":\"Otra#Clave2026\"}")
                .exchange()
                .expectStatus().isNoContent();

        expectSessionInvalid(currentSession(first));
        expectSessionInvalid(currentSession(second));
        assertThat(installation.single("SELECT count(*) AS total FROM access.session WHERE revoked_at IS NULL"))
                .containsEntry("total", 0L);
        assertThat(installation.dump(TABLES)).doesNotContain(first).doesNotContain(second);
    }

    private void start() {
        application = installation.start("Ana Gómez", EMAIL);
        String port = application.getEnvironment().getProperty("local.server.port");
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(30)).build();
    }

    /**
     * Starts the application and creates the password of the administrator with the link of the log.
     */
    private void startWithPassword(CapturedOutput output) {
        start();
        Matcher matcher = CREATE_LINK.matcher(output.getOut());
        assertThat(matcher.find()).as("the link to create the password in the log").isTrue();
        client.post().uri(RESET).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"token\":\"" + matcher.group(1) + "\",\"password\":\"" + PASSWORD + "\"}")
                .exchange()
                .expectStatus().isNoContent();
    }

    /**
     * Signs in and returns the token of the cookie.
     */
    private String signIn() {
        ResponseCookie cookie = client.post().uri(SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}").exchange()
                .expectStatus().isOk()
                .expectBody().returnResult().getResponseCookies().getFirst(COOKIE);
        assertThat(cookie).as("the session cookie").isNotNull();
        return cookie.getValue();
    }

    private WebTestClient.ResponseSpec currentSession(String token) {
        return client.get().uri(CURRENT_SESSION).cookie(COOKIE, token).exchange();
    }

    private WebTestClient.ResponseSpec signOut(String token) {
        return client.post().uri(SIGN_OUT).cookie(COOKIE, token).exchange();
    }

    private static void expectSessionInvalid(WebTestClient.ResponseSpec response) {
        response.expectStatus().isUnauthorized()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SESSION_INVALID")
                .jsonPath("$.title").isEqualTo("Sesión no válida")
                .jsonPath("$.detail").isEqualTo("Tu sesión terminó. Inicia sesión de nuevo.");
    }
}
