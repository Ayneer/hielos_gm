package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.organization.value.SiteNameValue;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

/**
 * FR-ORG-003: only the administrator creates and edits the sites of the organization, over HTTP and
 * against PostgreSQL. Each creation and change is saved together with its audit event and its
 * idempotency key, or nothing is saved.
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}). The
 * administrator creates the password with the link of the log and signs in. The user with another role
 * is prepared in the database with an open session, because creating users and roles arrives with
 * FR-ACC-005 and FR-ACC-006.
 */
@ExtendWith(OutputCaptureExtension.class)
class SiteManagementTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String SITES = "/api/v1/sites";
    private static final String COOKIE = "HGM_SESSION";
    private static final String EMAIL = "admin@hielosgm.co";
    private static final String PASSWORD = "Hielo#2026 frío";
    private static final String SELLER_TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";

    private FreshInstallation installation;
    private ConfigurableApplicationContext application;
    private WebTestClient client;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_org_003");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-ORG-003: the administrator creates, lists and renames sites, and each change is audited")
    void administratorManagesSites(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String key = UUID.randomUUID().toString();

        create(token, key, " Sede principal ")
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Sede principal")
                .jsonPath("$.data.status").isEqualTo("ACTIVE")
                .jsonPath("$.data.version").isEqualTo(0);
        String id = siteId("Sede principal");
        create(token, UUID.randomUUID().toString(), "Bodega norte").expectStatus().isCreated();

        client.get().uri(SITES).cookie(COOKIE, token).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.length()").isEqualTo(2)
                .jsonPath("$.data[0].name").isEqualTo("Bodega norte")
                .jsonPath("$.data[1].name").isEqualTo("Sede principal");

        rename(token, id, "Sede centro", 0)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.id").isEqualTo(id)
                .jsonPath("$.data.name").isEqualTo("Sede centro")
                .jsonPath("$.data.version").isEqualTo(1);

        Map<String, Object> site = installation.single(
                "SELECT s.name, s.status, s.version, s.organization_id = u.organization_id AS same_organization"
                        + " FROM organization.site s CROSS JOIN access.users u WHERE s.id = '" + id + "'");
        assertThat(site).containsEntry("name", "Sede centro").containsEntry("status", "ACTIVE")
                .containsEntry("version", 1L).containsEntry("same_organization", true);
        List<Map<String, Object>> events = installation.rows("SELECT a.action, a.previous_value::text AS previous,"
                + " a.new_value::text AS new, a.created_by = u.id AS by_administrator FROM audit.audit_log a"
                + " CROSS JOIN access.users u WHERE a.entity_type = 'site' AND a.entity_id = '" + id + "'"
                + " ORDER BY a.created_at, a.action");
        assertThat(events).containsExactly(
                Map.of("action", "organization.create-site", "previous", "{}",
                        "new", "{\"name\": \"Sede principal\"}", "by_administrator", true),
                Map.of("action", "organization.rename-site", "previous", "{\"name\": \"Sede principal\"}",
                        "new", "{\"name\": \"Sede centro\"}", "by_administrator", true));
    }

    @Test
    @DisplayName("FR-ORG-003: a user with another role is rejected with 403 ACCESS_DENIED and changes nothing")
    void otherRoleIsRejected(CapturedOutput output) throws SQLException {
        String administratorToken = startAndSignIn(output);
        create(administratorToken, UUID.randomUUID().toString(), "Sede principal").expectStatus().isCreated();
        String id = siteId("Sede principal");
        prepareSellerWithSession(id);

        expectAccessDenied(client.get().uri(SITES).cookie(COOKIE, SELLER_TOKEN).exchange());
        expectAccessDenied(create(SELLER_TOKEN, UUID.randomUUID().toString(), "Sede del vendedor"));
        expectAccessDenied(rename(SELLER_TOKEN, id, "Sede del vendedor", 0));

        assertThat(installation.rows("SELECT name, version FROM organization.site"))
                .containsExactly(Map.of("name", "Sede principal", "version", 0L));
        assertThat(installation.rows("SELECT action FROM audit.audit_log WHERE entity_type = 'site'")).hasSize(1);
        assertThat(installation.rows("SELECT operation FROM idempotency.idempotency_record")).hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-003: a retry with the same key gives the same site and a repeated name is SITE_NAME_TAKEN")
    void retryAndRepeatedName(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String key = UUID.randomUUID().toString();

        create(token, key, "Sede principal").expectStatus().isCreated();
        String id = siteId("Sede principal");
        create(token, key, "Sede principal").expectStatus().isCreated()
                .expectBody().jsonPath("$.data.id").isEqualTo(id);
        create(token, UUID.randomUUID().toString(), "SEDE PRINCIPAL").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("SITE_NAME_TAKEN")
                .jsonPath("$.detail").isEqualTo("Ya existe una sede con ese nombre. Escribe otro.");
        create(token, UUID.randomUUID().toString(), "   ").expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("SITE_NAME_INVALID");

        create(token, UUID.randomUUID().toString(), "Bodega").expectStatus().isCreated();
        rename(token, siteId("Bodega"), "sede principal", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("SITE_NAME_TAKEN");

        assertThat(installation.rows("SELECT name FROM organization.site ORDER BY name"))
                .containsExactly(Map.of("name", "Bodega"), Map.of("name", "Sede principal"));
        assertThat(installation.rows("SELECT action FROM audit.audit_log WHERE entity_type = 'site'")).hasSize(2);
    }

    @Test
    @DisplayName("FR-ORG-003: an old version is CONCURRENT_MODIFICATION and a site of another organization is not"
            + " found")
    void oldVersionAndForeignSite(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        create(token, UUID.randomUUID().toString(), "Sede principal").expectStatus().isCreated();
        String id = siteId("Sede principal");
        rename(token, id, "Sede centro", 0).expectStatus().isOk();

        rename(token, id, "Sede sur", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("CONCURRENT_MODIFICATION");
        installation.execute("INSERT INTO organization.organization (id, status)"
                + " VALUES ('00000000-0000-0000-0000-0000000000c2', 'ACTIVE')");
        installation.execute("INSERT INTO organization.site (id, organization_id, name, status) VALUES"
                + " ('00000000-0000-0000-0000-0000000000d2', '00000000-0000-0000-0000-0000000000c2', 'Ajena',"
                + " 'ACTIVE')");
        rename(token, "00000000-0000-0000-0000-0000000000d2", "Mía", 0).expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
        client.get().uri(SITES).cookie(COOKIE, token).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.data.length()").isEqualTo(1);

        assertThat(installation.single("SELECT name, version FROM organization.site WHERE id = '" + id + "'"))
                .containsEntry("name", "Sede centro").containsEntry("version", 1L);
        assertThat(installation.single("SELECT name FROM organization.site WHERE organization_id ="
                + " '00000000-0000-0000-0000-0000000000c2'")).containsEntry("name", "Ajena");
    }

    @Test
    @DisplayName("FR-ORG-003: only a repeated name is SITE_NAME_TAKEN; another violation, such as a missing"
            + " organization, stays as it is")
    void otherViolationIsNotTakenName(CapturedOutput output) {
        startAndSignIn(output);
        SiteRepository sitesRepository = application.getBean(SiteRepository.class);

        StepVerifier.create(sitesRepository.create(Site.create(
                UUID.fromString("00000000-0000-0000-0000-0000000000c9"), new SiteNameValue("Sede principal"))))
                .verifyError(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: a failure after saving the site undoes the site, the audit and the key")
    void failureInTheMiddleSavesNothing(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        create(token, UUID.randomUUID().toString(), "Sede principal").expectStatus().isCreated();
        String id = siteId("Sede principal");
        installation.execute("CREATE FUNCTION audit.fail_site_audit() RETURNS trigger LANGUAGE plpgsql AS $$"
                + " BEGIN RAISE EXCEPTION 'audit unavailable'; END; $$");
        installation.execute("CREATE TRIGGER fail_site_audit BEFORE INSERT ON audit.audit_log FOR EACH ROW"
                + " WHEN (NEW.entity_type = 'site') EXECUTE FUNCTION audit.fail_site_audit()");
        String key = UUID.randomUUID().toString();

        create(token, key, "Bodega").expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("INTERNAL_ERROR");
        rename(token, id, "Sede centro", 0).expectStatus().is5xxServerError();

        assertThat(installation.rows("SELECT name, version FROM organization.site"))
                .containsExactly(Map.of("name", "Sede principal", "version", 0L));
        assertThat(installation.rows("SELECT action FROM audit.audit_log WHERE entity_type = 'site'")).hasSize(1);
        assertThat(installation.rows("SELECT operation FROM idempotency.idempotency_record WHERE idempotency_key = '"
                + key + "'")).isEmpty();
    }

    /**
     * Starts the application, creates the password of the administrator with the link of the log and
     * signs in; returns the token of the cookie.
     */
    private String startAndSignIn(CapturedOutput output) {
        application = installation.start("Ana Gómez", EMAIL);
        String port = application.getEnvironment().getProperty("local.server.port");
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(30)).build();
        Matcher matcher = CREATE_LINK.matcher(output.getOut());
        assertThat(matcher.find()).as("the link to create the password in the log").isTrue();
        client.post().uri("/api/v1/auth/password-reset").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"token\":\"" + matcher.group(1) + "\",\"password\":\"" + PASSWORD + "\"}")
                .exchange()
                .expectStatus().isNoContent();
        ResponseCookie cookie = client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}").exchange()
                .expectStatus().isOk()
                .expectBody().returnResult().getResponseCookies().getFirst(COOKIE);
        assertThat(cookie).as("the session cookie").isNotNull();
        return cookie.getValue();
    }

    /**
     * Prepares an active user of the organization with a role of the given site and an open session with
     * {@link #SELLER_TOKEN}, as FR-ACC-005 and FR-ACC-006 will create them.
     */
    private void prepareSellerWithSession(String siteId) throws SQLException {
        installation.execute("INSERT INTO access.users (id, organization_id, name, email, password_hash, status,"
                + " created_at) SELECT '00000000-0000-0000-0000-0000000000b2', id, 'Luis Pérez', 'luis@hielosgm.co',"
                + " 'not-used', 'ACTIVE', now() FROM organization.organization");
        installation.execute("INSERT INTO access.role (id, organization_id, name, scope, status) SELECT"
                + " '00000000-0000-0000-0000-0000000000e2', id, 'SELLER', 'SITE', 'ACTIVE'"
                + " FROM organization.organization");
        installation.execute("INSERT INTO access.user_site_role (user_id, site_id, role_id, status) VALUES"
                + " ('00000000-0000-0000-0000-0000000000b2', '" + siteId + "', '00000000-0000-0000-0000-0000000000e2',"
                + " 'ACTIVE')");
        installation.execute("INSERT INTO access.session (user_id, token_hash, created_at, expires_at) VALUES"
                + " ('00000000-0000-0000-0000-0000000000b2', '" + FreshInstallation.sha256(SELLER_TOKEN) + "', now(),"
                + " now() + interval '1 hour')");
    }

    private String siteId(String name) throws SQLException {
        return installation.single("SELECT id FROM organization.site WHERE name = '" + name + "'")
                .get("id").toString();
    }

    private WebTestClient.ResponseSpec create(String token, String key, String name) {
        return client.post().uri(SITES).cookie(COOKIE, token).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name))
                .exchange();
    }

    private WebTestClient.ResponseSpec rename(String token, String id, String name, long version) {
        return client.put().uri(SITES + "/" + id).cookie(COOKIE, token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "version", version))
                .exchange();
    }

    private static void expectAccessDenied(WebTestClient.ResponseSpec response) {
        response.expectStatus().isForbidden()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("ACCESS_DENIED")
                .jsonPath("$.title").isEqualTo("Sin permiso")
                .jsonPath("$.detail").isEqualTo("No tienes permiso para esta acción.");
    }
}
