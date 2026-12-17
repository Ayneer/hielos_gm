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
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * FR-ACC-001: an active user with a valid email and password signs in, gets a session of 24 hours in an
 * HttpOnly cookie and sees the roles; a wrong password, an email without account or a user who cannot
 * sign in are rejected the same way (ADR-009).
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}). The
 * administrator creates the password with the link of FR-ACC-009, read from the log, and then signs in
 * over HTTP.
 */
@ExtendWith(OutputCaptureExtension.class)
class SignInTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String SIGN_IN = "/api/v1/auth/login";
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
        installation = new FreshInstallation("fr_acc_001");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-ACC-001: an active user with valid credentials signs in and gets the session cookie and the roles")
    void validCredentialsSignIn(CapturedOutput output) throws SQLException {
        startWithPassword(output);

        EntityExchangeResult<byte[]> result = signIn(" Admin@HielosGM.co ", PASSWORD)
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectCookie().httpOnly(COOKIE, true)
                .expectCookie().secure(COOKIE, true)
                .expectCookie().sameSite(COOKIE, "Strict")
                .expectCookie().path(COOKIE, "/api")
                .expectCookie().maxAge(COOKIE, Duration.ofHours(24))
                .expectBody()
                .jsonPath("$.data.user.name").isEqualTo("Ana Gómez")
                .jsonPath("$.data.user.email").isEqualTo(EMAIL)
                .jsonPath("$.data.roles.length()").isEqualTo(1)
                .jsonPath("$.data.roles[0].name").isEqualTo("ADMINISTRATOR")
                .jsonPath("$.data.roles[0].scope").isEqualTo("ORGANIZATION")
                .jsonPath("$.data.expiresAt").value(String.class, expiresAt -> assertThat(expiresAt).endsWith("-05:00"))
                .returnResult();

        String token = cookieValue(result);
        assertThat(token).matches("[A-Za-z0-9_-]{43}");
        Map<String, Object> session = installation.single("SELECT s.user_id::text AS user_id, s.token_hash,"
                + " s.created_at, s.expires_at, s.revoked_at FROM access.session s");
        String userId = (String) installation.single("SELECT id::text AS id FROM access.users").get("id");
        assertThat(session).containsEntry("user_id", userId).containsEntry("revoked_at", null)
                .containsEntry("token_hash", FreshInstallation.sha256(token));
        assertThat(Duration.between((OffsetDateTime) session.get("created_at"),
                (OffsetDateTime) session.get("expires_at"))).isEqualTo(Duration.ofHours(24));
        assertThat(new String(result.getResponseBody())).contains("\"id\":\"" + userId + "\"")
                .doesNotContain(token).doesNotContain("argon2");
        assertThat(installation.dump(TABLES)).doesNotContain(token).doesNotContain(PASSWORD);
        assertThat(output.getOut()).doesNotContain(token).doesNotContain(PASSWORD);
    }

    @Test
    @DisplayName("FR-ACC-001: each sign-in opens its own session with a different token")
    void eachSignInOpensSession(CapturedOutput output) throws SQLException {
        startWithPassword(output);

        String first = cookieValue(signIn(EMAIL, PASSWORD).expectStatus().isOk().expectBody().returnResult());
        String second = cookieValue(signIn(EMAIL, PASSWORD).expectStatus().isOk().expectBody().returnResult());

        assertThat(first).isNotEqualTo(second);
        assertThat(installation.single("SELECT count(*) AS total FROM access.session")).containsEntry("total", 2L);
    }

    @Test
    @DisplayName("FR-ACC-001: a wrong password is rejected with 401 INVALID_CREDENTIALS and opens no session")
    void wrongPasswordIsRejected(CapturedOutput output) throws SQLException {
        startWithPassword(output);

        expectRejected(signIn(EMAIL, "Hielo#2026 frio"));
        expectRejected(signIn(EMAIL, "A#1" + "a".repeat(126)));

        assertThat(installation.single("SELECT count(*) AS total FROM access.session")).containsEntry("total", 0L);
    }

    @Test
    @DisplayName("FR-ACC-001: an email without account is rejected with the same answer as a wrong password")
    void unknownEmailIsRejectedTheSameWay(CapturedOutput output) throws SQLException {
        startWithPassword(output);

        String unknown = new String(expectRejected(signIn("nadie@hielosgm.co", PASSWORD)));
        String wrong = new String(expectRejected(signIn(EMAIL, "Otra#Clave9")));

        assertThat(unknown).isEqualTo(wrong);
        assertThat(installation.single("SELECT count(*) AS total FROM access.session")).containsEntry("total", 0L);
    }

    @Test
    @DisplayName("FR-ACC-001: a user who cannot sign in (still without password) is rejected and gets no session")
    void userWhoCannotSignInIsRejected() throws SQLException {
        start();

        expectRejected(signIn(EMAIL, PASSWORD));

        assertThat(installation.single("SELECT status FROM access.users")).containsEntry("status", "PENDING_PASSWORD");
        assertThat(installation.single("SELECT count(*) AS total FROM access.session")).containsEntry("total", 0L);
    }

    @Test
    @DisplayName("FR-ACC-001: a sign-in without valid email, without password or without body is INVALID_REQUEST")
    void malformedSignInIsRejected(CapturedOutput output) throws SQLException {
        startWithPassword(output);

        for (String body : new String[] {"{\"email\":\"admin\",\"password\":\"x\"}",
            "{\"email\":\"" + EMAIL + "\",\"password\":\"\"}", "{\"email\":\"" + EMAIL + "\"}", "{"}) {
            client.post().uri(SIGN_IN).contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange()
                    .expectStatus().isBadRequest()
                    .expectCookie().doesNotExist(COOKIE)
                    .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        }
        assertThat(installation.single("SELECT count(*) AS total FROM access.session")).containsEntry("total", 0L);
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

    private WebTestClient.ResponseSpec signIn(String email, String password) {
        return client.post().uri(SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}").exchange();
    }

    private static byte[] expectRejected(WebTestClient.ResponseSpec response) {
        return response.expectStatus().isUnauthorized()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectCookie().doesNotExist(COOKIE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_CREDENTIALS")
                .jsonPath("$.title").isEqualTo("Correo o contraseña incorrectos")
                .jsonPath("$.detail").isEqualTo("El correo o la contraseña no son correctos.")
                .returnResult().getResponseBody();
    }

    private static String cookieValue(EntityExchangeResult<byte[]> result) {
        ResponseCookie cookie = result.getResponseCookies().getFirst(COOKIE);
        assertThat(cookie).as("the session cookie").isNotNull();
        return cookie.getValue();
    }
}
