package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * FR-ORG-002: the records of a site stay in their site and do not mix, over HTTP and against
 * PostgreSQL. The storage locations are the first records by site: each request names its active site in
 * the header {@code X-Site-Id} (ADR-011) and only reads and writes in that site.
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}). The
 * administrator creates the password with the link of the log, signs in and creates the sites. The user
 * with a role of a site is prepared in the database with an open session, because creating users and
 * roles arrives with FR-ACC-005 and FR-ACC-006.
 */
@ExtendWith(OutputCaptureExtension.class)
class SiteIsolationTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String SITES = "/api/v1/sites";
    private static final String STORAGE_LOCATIONS = "/api/v1/storage-locations";
    private static final String SESSION = "/api/v1/auth/session";
    private static final String SITE_HEADER = "X-Site-Id";
    private static final String COOKIE = "HGM_SESSION";
    private static final String EMAIL = "admin@hielosgm.co";
    private static final String PASSWORD = "Hielo#2026 frío";
    private static final String SELLER_TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";

    private FreshInstallation installation;
    private ConfigurableApplicationContext application;
    private WebTestClient client;
    private String kilogram;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_org_002");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location created in one site is listed and read only in that site")
    void isolationBetweenTwoSites(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String north = createSite(token, "Sede norte");
        String south = createSite(token, "Sede sur");

        createStorageLocation(token, north, UUID.randomUUID().toString(), " Congelador 1 ", "204")
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.data.siteId").isEqualTo(north)
                .jsonPath("$.data.name").isEqualTo("Congelador 1")
                .jsonPath("$.data.unit.id").isEqualTo(kilogram)
                .jsonPath("$.data.unit.symbol").isEqualTo("kg")
                .jsonPath("$.data.capacity").isEqualTo("204.000")
                .jsonPath("$.data.status").isEqualTo("ACTIVE")
                .jsonPath("$.data.version").isEqualTo(0);
        createStorageLocation(token, south, UUID.randomUUID().toString(), "Congelador sur", "150.5")
                .expectStatus().isCreated();
        String northFreezer = storageLocationId("Congelador 1");

        list(token, north).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.length()").isEqualTo(1)
                .jsonPath("$.data[0].id").isEqualTo(northFreezer)
                .jsonPath("$.data[0].siteId").isEqualTo(north);
        list(token, south).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.length()").isEqualTo(1)
                .jsonPath("$.data[0].name").isEqualTo("Congelador sur")
                .jsonPath("$.data[0].capacity").isEqualTo("150.500");
        find(token, north, northFreezer).expectStatus().isOk()
                .expectBody().jsonPath("$.data.name").isEqualTo("Congelador 1");
        find(token, south, northFreezer).expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");

        assertThat(installation.rows("SELECT l.name, l.site_id::text AS site, l.capacity::text AS capacity,"
                + " l.organization_id = s.organization_id AS same_organization FROM organization.storage_location l"
                + " JOIN organization.site s ON s.id = l.site_id ORDER BY l.name"))
                .containsExactly(
                        Map.of("name", "Congelador 1", "site", north, "capacity", "204.000",
                                "same_organization", true),
                        Map.of("name", "Congelador sur", "site", south, "capacity", "150.500",
                                "same_organization", true));
        assertThat(installation.single("SELECT a.action, a.new_value::text AS new,"
                + " a.created_by = u.id AS by_administrator FROM audit.audit_log a CROSS JOIN access.users u"
                + " WHERE a.entity_type = 'storage-location'"
                + " AND a.entity_id = '" + northFreezer + "'"))
                .containsEntry("action", "organization.create-storage-location")
                .containsEntry("new", "{\"name\": \"Congelador 1\", \"siteId\": \"" + north
                        + "\", \"unitId\": \"" + kilogram + "\", \"capacity\": \"204.000\"}")
                .containsEntry("by_administrator", true);
    }

    @Test
    @DisplayName("FR-ORG-002: without active site, with one that is not a UUID or with a site of another"
            + " organization nothing is read or saved")
    void activeSiteIsChecked(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String north = createSite(token, "Sede norte");
        createStorageLocation(token, north, UUID.randomUUID().toString(), "Congelador 1", "204")
                .expectStatus().isCreated();
        installation.execute("INSERT INTO organization.organization (id, status)"
                + " VALUES ('00000000-0000-0000-0000-0000000000c2', 'ACTIVE')");
        installation.execute("INSERT INTO organization.site (id, organization_id, name, status) VALUES"
                + " ('00000000-0000-0000-0000-0000000000d2', '00000000-0000-0000-0000-0000000000c2', 'Ajena',"
                + " 'ACTIVE')");

        client.get().uri(STORAGE_LOCATIONS).cookie(COOKIE, token).exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("ACTIVE_SITE_REQUIRED")
                .jsonPath("$.detail").isEqualTo("Elige la sede en la que estás trabajando e intenta de nuevo.");
        list(token, "sede-norte").expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        list(token, "00000000-0000-0000-0000-0000000000d2").expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
        createStorageLocation(token, "00000000-0000-0000-0000-0000000000d2", UUID.randomUUID().toString(),
                "Congelador ajeno", "10").expectStatus().isNotFound();
        createStorageLocation(token, UUID.randomUUID().toString(), UUID.randomUUID().toString(), "Congelador", "10")
                .expectStatus().isNotFound();
        createStorageLocation(token, north, UUID.randomUUID().toString(), "Congelador 2", "0")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("STORAGE_CAPACITY_INVALID");
        createStorageLocation(token, north, UUID.randomUUID().toString(), "Congelador 2",
                UUID.randomUUID().toString(), "10")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("STORAGE_UNIT_INVALID")
                .jsonPath("$.detail").isEqualTo("Elige una unidad de medida activa para el almacenamiento.");

        assertThat(installation.rows("SELECT name FROM organization.storage_location"))
                .containsExactly(Map.of("name", "Congelador 1"));
        assertThat(installation.rows("SELECT action FROM audit.audit_log WHERE entity_type = 'storage-location'"))
                .hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-002: the session lists the sites that each user sees; a role of a site sees only its own")
    void sessionListsVisibleSites(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String south = createSite(token, "Sede sur");
        String north = createSite(token, "Sede norte");
        prepareSellerWithSession(south);

        client.get().uri(SESSION).cookie(COOKIE, token).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.sites.length()").isEqualTo(2)
                .jsonPath("$.data.sites[0].id").isEqualTo(north)
                .jsonPath("$.data.sites[0].name").isEqualTo("Sede norte")
                .jsonPath("$.data.sites[1].id").isEqualTo(south);
        client.get().uri(SESSION).cookie(COOKIE, SELLER_TOKEN).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.sites.length()").isEqualTo(1)
                .jsonPath("$.data.sites[0].id").isEqualTo(south);
        client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.data.sites.length()").isEqualTo(2);
    }

    @Test
    @DisplayName("FR-ORG-002: a user with another role is denied the storage locations, even of its own site")
    void otherRoleIsDenied(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String north = createSite(token, "Sede norte");
        prepareSellerWithSession(north);

        list(SELLER_TOKEN, north).expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("ACCESS_DENIED");
        createStorageLocation(SELLER_TOKEN, north, UUID.randomUUID().toString(), "Congelador", "10")
                .expectStatus().isForbidden();

        assertThat(installation.rows("SELECT name FROM organization.storage_location")).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: a retry with the same key gives the same storage location without creating another")
    void retryCreatesOne(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String north = createSite(token, "Sede norte");
        String key = UUID.randomUUID().toString();

        createStorageLocation(token, north, key, "Congelador 1", "204").expectStatus().isCreated();
        String id = storageLocationId("Congelador 1");
        createStorageLocation(token, north, key, "Congelador 1", "204.0").expectStatus().isCreated()
                .expectBody().jsonPath("$.data.id").isEqualTo(id);
        createStorageLocation(token, north, key, "Congelador 2", "204").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("IDEMPOTENCY_KEY_REUSED");

        List<Map<String, Object>> rows = installation.rows("SELECT name FROM organization.storage_location");
        assertThat(rows).containsExactly(Map.of("name", "Congelador 1"));
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location is edited only from its site, in the version that was read")
    void editOnlyFromItsSite(CapturedOutput output) throws SQLException {
        String token = startAndSignIn(output);
        String north = createSite(token, "Sede norte");
        String south = createSite(token, "Sede sur");
        createStorageLocation(token, north, UUID.randomUUID().toString(), "Congelador 1", "204")
                .expectStatus().isCreated();
        String freezer = storageLocationId("Congelador 1");

        update(token, south, freezer, "Congelador ajeno", "10", 0).expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
        update(token, north, freezer, "Congelador 1", "250.5", 0).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Congelador 1")
                .jsonPath("$.data.capacity").isEqualTo("250.500")
                .jsonPath("$.data.version").isEqualTo(1);
        update(token, north, freezer, "Congelador grande", "250.5", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("CONCURRENT_MODIFICATION");

        assertThat(installation.single("SELECT name, site_id::text AS site, capacity::text AS capacity, version"
                + " FROM organization.storage_location WHERE id = '" + freezer + "'"))
                .containsEntry("name", "Congelador 1")
                .containsEntry("site", north)
                .containsEntry("capacity", "250.500")
                .containsEntry("version", 1L);
        assertThat(installation.single("SELECT previous_value::text AS previous, new_value::text AS new"
                + " FROM audit.audit_log WHERE action = 'organization.update-storage-location'"
                + " AND entity_id = '" + freezer + "'"))
                .containsEntry("previous", "{\"capacity\": \"204.000\"}")
                .containsEntry("new", "{\"capacity\": \"250.500\"}");
    }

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
                .expectBody().jsonPath("$.data.sites.length()").isEqualTo(0)
                .returnResult().getResponseCookies().getFirst(COOKIE);
        assertThat(cookie).as("the session cookie").isNotNull();
        kilogram = client.post().uri("/api/v1/measurement-units").cookie(COOKIE, cookie.getValue())
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilogramo\",\"symbol\":\"kg\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class).returnResult().getResponseBody()
                .replaceAll(".*\"id\":\"([0-9a-f-]{36})\".*", "$1");
        return cookie.getValue();
    }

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

    private String createSite(String token, String name) throws SQLException {
        client.post().uri(SITES).cookie(COOKIE, token).header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\"}")
                .exchange()
                .expectStatus().isCreated();
        return installation.single("SELECT id FROM organization.site WHERE name = '" + name + "'")
                .get("id").toString();
    }

    private String storageLocationId(String name) throws SQLException {
        return installation.single("SELECT id FROM organization.storage_location WHERE name = '" + name + "'")
                .get("id").toString();
    }

    private WebTestClient.ResponseSpec createStorageLocation(String token, String siteId, String key, String name,
            String capacity) {
        return createStorageLocation(token, siteId, key, name, kilogram, capacity);
    }

    private WebTestClient.ResponseSpec createStorageLocation(String token, String siteId, String key, String name,
            String unit, String capacity) {
        return client.post().uri(STORAGE_LOCATIONS).cookie(COOKIE, token).header(SITE_HEADER, siteId)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\",\"unitId\":\"" + unit + "\",\"capacity\":\""
                        + capacity + "\"}")
                .exchange();
    }

    private WebTestClient.ResponseSpec list(String token, String siteId) {
        return client.get().uri(STORAGE_LOCATIONS).cookie(COOKIE, token).header(SITE_HEADER, siteId).exchange();
    }

    private WebTestClient.ResponseSpec update(String token, String siteId, String id, String name,
            String capacity, long version) {
        return client.put().uri(STORAGE_LOCATIONS + "/" + id).cookie(COOKIE, token).header(SITE_HEADER, siteId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\",\"unitId\":\"" + kilogram + "\",\"capacity\":\""
                        + capacity + "\",\"version\":" + version + "}")
                .exchange();
    }

    private WebTestClient.ResponseSpec find(String token, String siteId, String id) {
        return client.get().uri(STORAGE_LOCATIONS + "/" + id).cookie(COOKIE, token).header(SITE_HEADER, siteId)
                .exchange();
    }
}
