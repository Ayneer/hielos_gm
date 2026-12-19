package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import java.sql.SQLException;
import java.time.Duration;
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
 * FR-CAT-004: the measurement units of the organization over HTTP and against PostgreSQL. The
 * administrator creates, edits, disables and deletes them; names and symbols are unique without regard
 * to capital letters; a unit in use by a storage location of any site is not deleted; a storage location
 * takes only an active unit and may change it; and the migration turns the storage locations of the
 * fixed code KG into a "Kilogramo (kg)" unit of their organization.
 *
 * <p>Each test starts the whole application on a new installation ({@link FreshInstallation}).
 */
@ExtendWith(OutputCaptureExtension.class)
class MeasurementUnitManagementTests {

    private static final Pattern CREATE_LINK =
            Pattern.compile("https://app\\.hielosgm\\.test/auth/create-password\\?token=([A-Za-z0-9_-]{43})");
    private static final String UNITS = "/api/v1/measurement-units";
    private static final String STORAGE_LOCATIONS = "/api/v1/storage-locations";
    private static final String SITE_HEADER = "X-Site-Id";
    private static final String COOKIE = "HGM_SESSION";
    private static final String KEY = "Idempotency-Key";
    private static final String EMAIL = "admin@hielosgm.co";
    private static final String PASSWORD = "Hielo#2026 frío";
    private static final String SELLER_TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String CODE = "$.code";

    private FreshInstallation installation;
    private ConfigurableApplicationContext application;
    private WebTestClient client;
    private String token;

    @BeforeEach
    void createEmptyDatabase() throws SQLException {
        installation = new FreshInstallation("fr_cat_004");
    }

    @AfterEach
    void stopApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    @DisplayName("FR-CAT-004: the administrator creates, lists, reads, edits and disables units, all audited")
    void administratorManagesUnits(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        String key = UUID.randomUUID().toString();

        create("Kilogramo", "kg", key).expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Kilogramo")
                .jsonPath("$.data.symbol").isEqualTo("kg")
                .jsonPath("$.data.status").isEqualTo("ACTIVE")
                .jsonPath("$.data.version").isEqualTo(0);
        String kilogram = unitId("Kilogramo");
        create("Kilogramo", "kg", key).expectStatus().isCreated()
                .expectBody().jsonPath("$.data.id").isEqualTo(kilogram);
        create(" bolsa ", " bl ", UUID.randomUUID().toString()).expectStatus().isCreated();

        client.get().uri(UNITS).cookie(COOKIE, token).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.length()").isEqualTo(2)
                .jsonPath("$.data[0].name").isEqualTo("bolsa")
                .jsonPath("$.data[0].symbol").isEqualTo("bl")
                .jsonPath("$.data[1].id").isEqualTo(kilogram);
        update(kilogram, "Kilogramo", "kg", "INACTIVE", 0).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.status").isEqualTo("INACTIVE")
                .jsonPath("$.data.version").isEqualTo(1);
        update(kilogram, "Kilo", "kg", "ACTIVE", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath(CODE).isEqualTo("CONCURRENT_MODIFICATION");
        client.get().uri(UNITS + "/" + kilogram).cookie(COOKIE, token).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.data.status").isEqualTo("INACTIVE");

        assertThat(installation.single("SELECT name, symbol, status, version FROM catalog.measurement_unit"
                + " WHERE id = '" + kilogram + "'"))
                .containsEntry("name", "Kilogramo").containsEntry("status", "INACTIVE").containsEntry("version", 1L);
        assertThat(installation.rows("SELECT action, previous_value::text AS previous, new_value::text AS new"
                + " FROM audit.audit_log WHERE entity_type = 'measurement-unit' AND entity_id = '" + kilogram + "'"
                + " ORDER BY created_at"))
                .containsExactly(
                        Map.of("action", "catalog.create-measurement-unit", "previous", "{}",
                                "new", "{\"name\": \"Kilogramo\", \"symbol\": \"kg\"}"),
                        Map.of("action", "catalog.update-measurement-unit", "previous", "{\"status\": \"ACTIVE\"}",
                                "new", "{\"status\": \"INACTIVE\"}"));
    }

    @Test
    @DisplayName("FR-CAT-004: a repeated name or symbol, without regard to capital letters, or a wrong one is"
            + " rejected and saves nothing")
    void namesAndSymbolsAreUnique(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        create("Kilogramo", "kg", UUID.randomUUID().toString()).expectStatus().isCreated();
        create("Libra", "lb", UUID.randomUUID().toString()).expectStatus().isCreated();
        String pound = unitId("Libra");

        create("KILOGRAMO", "kgr", UUID.randomUUID().toString()).expectStatus().isEqualTo(409)
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_NAME_TAKEN");
        create("Kilo", "KG", UUID.randomUUID().toString()).expectStatus().isEqualTo(409)
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_SYMBOL_TAKEN");
        update(pound, "kilogramo", "lb", "ACTIVE", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_NAME_TAKEN");
        update(pound, "Libra", "Kg", "ACTIVE", 0).expectStatus().isEqualTo(409)
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_SYMBOL_TAKEN");
        create(" ", "g", UUID.randomUUID().toString()).expectStatus().isBadRequest()
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_NAME_INVALID");
        create("Gramo", "g".repeat(11), UUID.randomUUID().toString()).expectStatus().isBadRequest()
                .expectBody().jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_SYMBOL_INVALID");

        assertThat(installation.rows("SELECT name, symbol, version FROM catalog.measurement_unit ORDER BY name"))
                .containsExactly(Map.of("name", "Kilogramo", "symbol", "kg", "version", 0L),
                        Map.of("name", "Libra", "symbol", "lb", "version", 0L));
    }

    @Test
    @DisplayName("FR-CAT-004: a unit in use by a storage location of any site is not deleted; once unused it is"
            + " deleted and audited")
    void deleteOnlyUnusedUnits(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        String south = createSite("Sede sur");
        create("Kilogramo", "kg", UUID.randomUUID().toString()).expectStatus().isCreated();
        create("Libra", "lb", UUID.randomUUID().toString()).expectStatus().isCreated();
        String kilogram = unitId("Kilogramo");
        String pound = unitId("Libra");
        createStorageLocation(south, "Congelador sur", kilogram).expectStatus().isCreated();
        String freezer = installation.single("SELECT id FROM organization.storage_location").get("id").toString();

        delete(kilogram).expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath(CODE).isEqualTo("MEASUREMENT_UNIT_IN_USE")
                .jsonPath("$.detail")
                .isEqualTo("Esta unidad la usa al menos un registro y no se puede eliminar. Puedes inhabilitarla.");
        updateStorageLocation(south, freezer, pound, 0).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.unit.id").isEqualTo(pound)
                .jsonPath("$.data.unit.symbol").isEqualTo("lb")
                .jsonPath("$.data.version").isEqualTo(1);
        delete(kilogram).expectStatus().isNoContent();
        delete(kilogram).expectStatus().isNotFound()
                .expectBody().jsonPath(CODE).isEqualTo("RESOURCE_NOT_FOUND");

        assertThat(installation.rows("SELECT name FROM catalog.measurement_unit"))
                .containsExactly(Map.of("name", "Libra"));
        assertThat(installation.single("SELECT previous_value::text AS previous, new_value::text AS new"
                + " FROM audit.audit_log WHERE action = 'catalog.delete-measurement-unit'"))
                .containsEntry("previous",
                        "{\"name\": \"Kilogramo\", \"status\": \"ACTIVE\", \"symbol\": \"kg\"}")
                .containsEntry("new", "{}");
        assertThat(installation.single("SELECT previous_value::text AS previous, new_value::text AS new"
                + " FROM audit.audit_log WHERE action = 'organization.update-storage-location'"))
                .containsEntry("previous", "{\"name\": \"Congelador sur\", \"unitId\": \"" + kilogram + "\"}")
                .containsEntry("new", "{\"name\": \"Congelador\", \"unitId\": \"" + pound + "\"}");
    }

    @Test
    @DisplayName("FR-CAT-004: a storage location takes only an active unit of the organization; one that already"
            + " has a unit disabled later keeps it")
    void storageLocationsUseActiveUnits(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        String north = createSite("Sede norte");
        create("Kilogramo", "kg", UUID.randomUUID().toString()).expectStatus().isCreated();
        create("Libra", "lb", UUID.randomUUID().toString()).expectStatus().isCreated();
        String kilogram = unitId("Kilogramo");
        String pound = unitId("Libra");
        installation.execute("INSERT INTO organization.organization (id, status)"
                + " VALUES ('00000000-0000-0000-0000-0000000000c2', 'ACTIVE')");
        installation.execute("INSERT INTO catalog.measurement_unit (id, organization_id, name, symbol, status)"
                + " VALUES ('00000000-0000-0000-0000-0000000000f2', '00000000-0000-0000-0000-0000000000c2',"
                + " 'Gramo', 'g', 'ACTIVE')");
        createStorageLocation(north, "Congelador 1", kilogram).expectStatus().isCreated();
        String freezer = installation.single("SELECT id FROM organization.storage_location").get("id").toString();
        update(kilogram, "Kilogramo", "kg", "INACTIVE", 0).expectStatus().isOk();
        update(pound, "Libra", "lb", "INACTIVE", 0).expectStatus().isOk();

        createStorageLocation(north, "Congelador 2", kilogram).expectStatus().isBadRequest()
                .expectBody().jsonPath(CODE).isEqualTo("STORAGE_UNIT_INVALID");
        createStorageLocation(north, "Congelador 2", "00000000-0000-0000-0000-0000000000f2")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath(CODE).isEqualTo("STORAGE_UNIT_INVALID");
        client.get().uri(UNITS + "/00000000-0000-0000-0000-0000000000f2").cookie(COOKIE, token).exchange()
                .expectStatus().isNotFound();
        updateStorageLocation(north, freezer, pound, 0).expectStatus().isBadRequest()
                .expectBody().jsonPath(CODE).isEqualTo("STORAGE_UNIT_INVALID");
        updateStorageLocation(north, freezer, kilogram, 0).expectStatus().isOk()
                .expectBody().jsonPath("$.data.unit.id").isEqualTo(kilogram);
        client.get().uri(STORAGE_LOCATIONS).cookie(COOKIE, token).header(SITE_HEADER, north).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.length()").isEqualTo(1)
                .jsonPath("$.data[0].unit.name").isEqualTo("Kilogramo");

        assertThat(installation.single("SELECT unit_id::text AS unit, version FROM organization.storage_location"))
                .containsEntry("unit", kilogram)
                .containsEntry("version", 1L);
    }

    @Test
    @DisplayName("FR-CAT-004: only a repeated name or symbol is a taken unit; another violation stays as it is")
    void otherViolationIsNotTakenUnit(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        installation.execute("ALTER TABLE catalog.measurement_unit ADD CONSTRAINT measurement_unit_test_ck"
                + " CHECK (name <> 'Prohibida')");
        MeasurementUnitRepository units = application.getBean(MeasurementUnitRepository.class);

        StepVerifier.create(units.create(MeasurementUnit.create(UUID.randomUUID(),
                new MeasurementUnitNameValue("Prohibida"), new MeasurementUnitSymbolValue("p"))))
                .verifyError(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("FR-CAT-004: a user with another role is denied the units and nothing changes")
    void otherRoleIsDenied(CapturedOutput output) throws SQLException {
        startAndSignIn(output);
        String north = createSite("Sede norte");
        create("Kilogramo", "kg", UUID.randomUUID().toString()).expectStatus().isCreated();
        String kilogram = unitId("Kilogramo");
        prepareSellerWithSession(north);

        client.get().uri(UNITS).cookie(COOKIE, SELLER_TOKEN).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath(CODE).isEqualTo("ACCESS_DENIED");
        client.post().uri(UNITS).cookie(COOKIE, SELLER_TOKEN).header(KEY, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"name\":\"Libra\",\"symbol\":\"lb\"}")
                .exchange()
                .expectStatus().isForbidden();
        client.delete().uri(UNITS + "/" + kilogram).cookie(COOKIE, SELLER_TOKEN).exchange()
                .expectStatus().isForbidden();

        assertThat(installation.rows("SELECT name FROM catalog.measurement_unit"))
                .containsExactly(Map.of("name", "Kilogramo"));
    }

    @Test
    @DisplayName("FR-CAT-004: the migration gives each organization with storage locations in KG its own unit"
            + " \"Kilogramo (kg)\" and points them to it; an organization without them gets no unit")
    void migrationTurnsKgIntoCatalogUnit(CapturedOutput output) throws SQLException {
        installation.migrateTo("7");
        for (String organization : new String[] {"c1", "c2", "c3"}) {
            installation.execute("INSERT INTO organization.organization (id, status)"
                    + " VALUES ('00000000-0000-0000-0000-0000000000" + organization + "', 'ACTIVE')");
        }
        for (String organization : new String[] {"c1", "c2"}) {
            installation.execute("INSERT INTO organization.site (id, organization_id, name, status) VALUES"
                    + " ('00000000-0000-0000-0000-0000000000d" + organization.charAt(1) + "',"
                    + " '00000000-0000-0000-0000-0000000000" + organization + "', 'Sede', 'ACTIVE')");
            for (String freezer : new String[] {"Congelador 1", "Congelador 2"}) {
                installation.execute("INSERT INTO organization.storage_location (organization_id, site_id, name,"
                        + " inventory_unit, capacity, status) VALUES ('00000000-0000-0000-0000-0000000000"
                        + organization + "', '00000000-0000-0000-0000-0000000000d" + organization.charAt(1)
                        + "', '" + freezer + "', 'KG', 204, 'ACTIVE')");
            }
        }

        startAndSignIn(output);

        assertThat(installation.rows("SELECT organization_id::text AS organization, name, symbol, status"
                + " FROM catalog.measurement_unit ORDER BY organization_id"))
                .containsExactly(
                        Map.of("organization", "00000000-0000-0000-0000-0000000000c1", "name", "Kilogramo",
                                "symbol", "kg", "status", "ACTIVE"),
                        Map.of("organization", "00000000-0000-0000-0000-0000000000c2", "name", "Kilogramo",
                                "symbol", "kg", "status", "ACTIVE"));
        assertThat(installation.rows("SELECT l.name FROM organization.storage_location l"
                + " JOIN catalog.measurement_unit u ON u.id = l.unit_id AND u.organization_id = l.organization_id"))
                .hasSize(4);
        assertThat(installation.rows("SELECT column_name FROM information_schema.columns"
                + " WHERE table_schema = 'organization' AND table_name = 'storage_location'"
                + " AND column_name IN ('inventory_unit', 'unit_id')"))
                .containsExactly(Map.of("column_name", "unit_id"));
    }

    private void startAndSignIn(CapturedOutput output) {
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
                .returnResult(Void.class).getResponseCookies().getFirst(COOKIE);
        assertThat(cookie).as("the session cookie").isNotNull();
        token = cookie.getValue();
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

    private String createSite(String name) throws SQLException {
        client.post().uri("/api/v1/sites").cookie(COOKIE, token).header(KEY, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\"}")
                .exchange()
                .expectStatus().isCreated();
        return installation.single("SELECT id FROM organization.site WHERE name = '" + name + "'")
                .get("id").toString();
    }

    private String unitId(String name) throws SQLException {
        return installation.single("SELECT id FROM catalog.measurement_unit WHERE name = '" + name + "'")
                .get("id").toString();
    }

    private WebTestClient.ResponseSpec create(String name, String symbol, String key) {
        return client.post().uri(UNITS).cookie(COOKIE, token).header(KEY, key)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\",\"symbol\":\"" + symbol + "\"}")
                .exchange();
    }

    private WebTestClient.ResponseSpec update(String id, String name, String symbol, String status, long version) {
        return client.put().uri(UNITS + "/" + id).cookie(COOKIE, token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\",\"symbol\":\"" + symbol + "\",\"status\":\"" + status
                        + "\",\"version\":" + version + "}")
                .exchange();
    }

    private WebTestClient.ResponseSpec delete(String id) {
        return client.delete().uri(UNITS + "/" + id).cookie(COOKIE, token).exchange();
    }

    private WebTestClient.ResponseSpec createStorageLocation(String siteId, String name, String unitId) {
        return client.post().uri(STORAGE_LOCATIONS).cookie(COOKIE, token).header(SITE_HEADER, siteId)
                .header(KEY, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"" + name + "\",\"unitId\":\"" + unitId + "\",\"capacity\":\"204\"}")
                .exchange();
    }

    private WebTestClient.ResponseSpec updateStorageLocation(String siteId, String id, String unitId, long version) {
        return client.put().uri(STORAGE_LOCATIONS + "/" + id).cookie(COOKIE, token).header(SITE_HEADER, siteId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador\",\"unitId\":\"" + unitId + "\",\"capacity\":\"204\",\"version\":"
                        + version + "}")
                .exchange();
    }
}
