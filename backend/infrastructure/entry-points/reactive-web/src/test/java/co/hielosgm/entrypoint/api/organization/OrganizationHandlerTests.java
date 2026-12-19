package co.hielosgm.entrypoint.api.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.shared.ActiveSites;
import co.hielosgm.entrypoint.api.shared.ApiErrorHandler;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.enums.StorageLocationStatus;
import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.exception.StorageCapacityInvalidException;
import co.hielosgm.model.organization.exception.StorageLocationNameInvalidException;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.organization.createsite.CreateSiteCommand;
import co.hielosgm.usecase.organization.createsite.CreateSiteResult;
import co.hielosgm.usecase.organization.createsite.CreateSiteUseCase;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationCommand;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationResult;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationUseCase;
import co.hielosgm.usecase.organization.findstoragelocation.FindStorageLocationQuery;
import co.hielosgm.usecase.organization.findstoragelocation.FindStorageLocationResult;
import co.hielosgm.usecase.organization.findstoragelocation.FindStorageLocationUseCase;
import co.hielosgm.usecase.organization.listsites.ListSitesQuery;
import co.hielosgm.usecase.organization.listsites.ListSitesUseCase;
import co.hielosgm.usecase.organization.liststoragelocations.ListStorageLocationsQuery;
import co.hielosgm.usecase.organization.liststoragelocations.ListStorageLocationsResult;
import co.hielosgm.usecase.organization.liststoragelocations.ListStorageLocationsUseCase;
import co.hielosgm.usecase.organization.renamesite.RenameSiteCommand;
import co.hielosgm.usecase.organization.renamesite.RenameSiteUseCase;
import co.hielosgm.usecase.organization.updatestoragelocation.UpdateStorageLocationCommand;
import co.hielosgm.usecase.organization.updatestoragelocation.UpdateStorageLocationResult;
import co.hielosgm.usecase.organization.updatestoragelocation.UpdateStorageLocationUseCase;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: the routes of the sites take the requester of the session, answer the site in
 * {@code data} and turn the broken rules into their stable codes: 403 for a requester who is not the
 * administrator. FR-ORG-002: the routes of the storage locations also pass the active site of the
 * header {@code X-Site-Id}. FR-CAT-004: a storage location carries the id of its measurement unit and
 * answers it with its name and symbol. The use cases are doubles; a filter stands for the session filter.
 */
class OrganizationHandlerTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SITE_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID KEY = UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73");
    private static final RequesterValue ADMINISTRATOR = new RequesterValue(USER, ORGANIZATION, List.of(
            new RoleAssignmentValue(RoleAssignmentValue.ADMINISTRATOR, RoleScope.ORGANIZATION, null)));
    private static final Site SITE = new Site(SITE_ID, ORGANIZATION, new SiteNameValue("Sede principal"),
            SiteStatus.ACTIVE, 2);
    private static final UUID OTHER_SITE_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d2");
    private static final UUID FREEZER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final UUID UNIT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
    private static final MeasurementUnit KILOGRAM = new MeasurementUnit(UNIT_ID, ORGANIZATION,
            new MeasurementUnitNameValue("Kilogramo"), new MeasurementUnitSymbolValue("kg"),
            MeasurementUnitStatus.ACTIVE, 0);
    private static final StorageLocation FREEZER = new StorageLocation(FREEZER_ID, ORGANIZATION, SITE_ID,
            new StorageLocationNameValue("Congelador 1"), UNIT_ID, StorageCapacityValue.parse("204"),
            StorageLocationStatus.ACTIVE, 0);
    private static final String UNIT_JSON = "\"unitId\":\"" + UNIT_ID + "\",";

    private final ListSitesUseCase listSitesUseCase = mock(ListSitesUseCase.class);
    private final CreateSiteUseCase createSiteUseCase = mock(CreateSiteUseCase.class);
    private final RenameSiteUseCase renameSiteUseCase = mock(RenameSiteUseCase.class);
    private final ListStorageLocationsUseCase listStorageLocationsUseCase = mock(ListStorageLocationsUseCase.class);
    private final CreateStorageLocationUseCase createStorageLocationUseCase =
            mock(CreateStorageLocationUseCase.class);
    private final FindStorageLocationUseCase findStorageLocationUseCase = mock(FindStorageLocationUseCase.class);
    private final UpdateStorageLocationUseCase updateStorageLocationUseCase =
            mock(UpdateStorageLocationUseCase.class);
    private final OrganizationHandler handler = new OrganizationHandler(listSitesUseCase, createSiteUseCase,
            renameSiteUseCase, listStorageLocationsUseCase, createStorageLocationUseCase, findStorageLocationUseCase,
            updateStorageLocationUseCase);

    @Test
    @DisplayName("FR-ORG-003: the administrator reads the sites in data, with their version")
    void listAnswersSites() {
        when(listSitesUseCase.execute(any())).thenReturn(Flux.just(SITE));

        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.SITES)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data[0].id").isEqualTo(SITE_ID.toString())
                .jsonPath("$.data[0].name").isEqualTo("Sede principal")
                .jsonPath("$.data[0].status").isEqualTo("ACTIVE")
                .jsonPath("$.data[0].version").isEqualTo(2);

        verify(listSitesUseCase).execute(new ListSitesQuery(ADMINISTRATOR));
    }

    @Test
    @DisplayName("FR-ORG-003: creating a site answers 201 with the site and its address")
    void createAnswersCreated() {
        when(createSiteUseCase.execute(any())).thenReturn(Mono.just(
                new CreateSiteResult(SITE_ID, "Sede principal", SiteStatus.ACTIVE, 0)));

        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.SITES)
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\" Sede principal \"}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location(OrganizationRouterRest.SITES + "/" + SITE_ID)
                .expectBody()
                .jsonPath("$.data.id").isEqualTo(SITE_ID.toString())
                .jsonPath("$.data.version").isEqualTo(0);

        verify(createSiteUseCase).execute(
                new CreateSiteCommand(ADMINISTRATOR, new IdempotencyKeyValue(KEY), " Sede principal "));
    }

    @ParameterizedTest(name = "FR-ORG-003: the Idempotency-Key \"{0}\" is rejected")
    @ValueSource(strings = {"", "not-a-uuid"})
    @DisplayName("FR-ORG-003: creating a site needs an Idempotency-Key that is a UUID")
    void createNeedsKey(String key) {
        WebTestClient.RequestBodySpec request = client(ADMINISTRATOR).post().uri(OrganizationRouterRest.SITES)
                .contentType(MediaType.APPLICATION_JSON);
        if (!key.isEmpty()) {
            request = request.header(IdempotencyKeyValue.HEADER, key);
        }

        request.bodyValue("{\"name\":\"Sede\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(createSiteUseCase);
    }

    @Test
    @DisplayName("FR-ORG-003: creating a site without body answers INVALID_REQUEST")
    void createNeedsBody() {
        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.SITES)
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
    }

    @Test
    @DisplayName("FR-ORG-003: editing a site passes the site, the name and the version that was read")
    void renameAnswersSavedSite() {
        when(renameSiteUseCase.execute(any())).thenReturn(Mono.just(SITE));

        client(ADMINISTRATOR).put().uri(OrganizationRouterRest.SITE, SITE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Sede principal\",\"version\":1}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Sede principal")
                .jsonPath("$.data.version").isEqualTo(2);

        verify(renameSiteUseCase).execute(new RenameSiteCommand(ADMINISTRATOR, SITE_ID, "Sede principal", 1));
    }

    @ParameterizedTest(name = "FR-ORG-003: the body {0} is malformed")
    @ValueSource(strings = {"{\"name\":\"Sede\"}", "{\"name\":\"Sede\",\"version\":-1}", ""})
    @DisplayName("FR-ORG-003: editing a site needs a body with a version that is not negative")
    void renameNeedsVersion(String body) {
        WebTestClient.RequestBodySpec request = client(ADMINISTRATOR).put().uri(OrganizationRouterRest.SITE, SITE_ID)
                .contentType(MediaType.APPLICATION_JSON);
        if (!body.isEmpty()) {
            request.bodyValue(body);
        }
        request.exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(renameSiteUseCase);
    }

    @Test
    @DisplayName("FR-ORG-003: editing a site whose id is not a UUID answers INVALID_REQUEST")
    void renameNeedsUuid() {
        client(ADMINISTRATOR).put().uri(OrganizationRouterRest.SITES + "/sede-1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Sede\",\"version\":0}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(renameSiteUseCase);
    }

    @Test
    @DisplayName("FR-ORG-003: a requester who is not the administrator gets 403 ACCESS_DENIED on every route")
    void otherRoleGetsForbidden() {
        RequesterValue seller = new RequesterValue(USER, ORGANIZATION, List.of());
        when(listSitesUseCase.execute(any())).thenReturn(Flux.error(new AccessDeniedException()));
        when(createSiteUseCase.execute(any())).thenReturn(Mono.error(new AccessDeniedException()));
        when(renameSiteUseCase.execute(any())).thenReturn(Mono.error(new AccessDeniedException()));

        client(seller).get().uri(OrganizationRouterRest.SITES).exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("ACCESS_DENIED");
        client(seller).post().uri(OrganizationRouterRest.SITES).header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"name\":\"Sede\"}").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("ACCESS_DENIED");
        client(seller).put().uri(OrganizationRouterRest.SITE, SITE_ID)
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"name\":\"Sede\",\"version\":0}").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("ACCESS_DENIED");
    }

    @Test
    @DisplayName("FR-ORG-003: the rules of the name, the site and the version answer their stable codes")
    void brokenRulesAnswerTheirCodes() {
        when(renameSiteUseCase.execute(any())).thenReturn(Mono.error(new SiteNameInvalidException()))
                .thenReturn(Mono.error(new SiteNameTakenException()))
                .thenReturn(Mono.error(new SiteNotFoundException(SITE_ID)))
                .thenReturn(Mono.error(new OptimisticLockingFailureException("old version")));

        assertThat(new String[] {rename(400), rename(409), rename(404), rename(409)})
                .containsExactly("SITE_NAME_INVALID", "SITE_NAME_TAKEN", "RESOURCE_NOT_FOUND",
                        "CONCURRENT_MODIFICATION");
    }

    @Test
    @DisplayName("FR-ORG-003: a route served without the session filter is an unexpected error")
    void routeWithoutFilterIsUnexpected() {
        client(null).get().uri(OrganizationRouterRest.SITES).exchange()
                .expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("INTERNAL_ERROR");
        verifyNoInteractions(listSitesUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002: the storage locations are listed from the active site of the header")
    void listStorageLocationsPassesActiveSite() {
        when(listStorageLocationsUseCase.execute(any()))
                .thenReturn(Flux.just(new ListStorageLocationsResult(FREEZER, KILOGRAM)));

        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data[0].id").isEqualTo(FREEZER_ID.toString())
                .jsonPath("$.data[0].siteId").isEqualTo(SITE_ID.toString())
                .jsonPath("$.data[0].name").isEqualTo("Congelador 1")
                .jsonPath("$.data[0].unit.id").isEqualTo(UNIT_ID.toString())
                .jsonPath("$.data[0].unit.name").isEqualTo("Kilogramo")
                .jsonPath("$.data[0].unit.symbol").isEqualTo("kg")
                .jsonPath("$.data[0].capacity").isEqualTo("204.000")
                .jsonPath("$.data[0].status").isEqualTo("ACTIVE")
                .jsonPath("$.data[0].version").isEqualTo(0);

        verify(listStorageLocationsUseCase).execute(new ListStorageLocationsQuery(ADMINISTRATOR, SITE_ID));
    }

    @Test
    @DisplayName("FR-ORG-002: without the header the use case gets no site and answers ACTIVE_SITE_REQUIRED")
    void withoutHeaderAnswersActiveSiteRequired() {
        when(listStorageLocationsUseCase.execute(any())).thenReturn(Flux.error(new ActiveSiteRequiredException()));

        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("ACTIVE_SITE_REQUIRED")
                .jsonPath("$.detail").isEqualTo("Elige la sede en la que estás trabajando e intenta de nuevo.");

        verify(listStorageLocationsUseCase).execute(new ListStorageLocationsQuery(ADMINISTRATOR, null));
    }

    @Test
    @DisplayName("FR-ORG-002: an active site that is not a UUID answers INVALID_REQUEST")
    void malformedHeaderIsInvalid() {
        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, "sede-1")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(listStorageLocationsUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002: creating a storage location answers 201 with it, created in the active site")
    void createStorageLocationAnswersCreated() {
        when(createStorageLocationUseCase.execute(any())).thenReturn(Mono.just(new CreateStorageLocationResult(
                FREEZER_ID, SITE_ID, "Congelador 1", UNIT_ID, "Kilogramo", "kg", new BigDecimal("204.500"),
                StorageLocationStatus.ACTIVE, 0)));

        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador 1\"," + UNIT_JSON + "\"capacity\":\"204.5\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location(OrganizationRouterRest.STORAGE_LOCATIONS + "/" + FREEZER_ID)
                .expectBody()
                .jsonPath("$.data.unit.id").isEqualTo(UNIT_ID.toString())
                .jsonPath("$.data.unit.name").isEqualTo("Kilogramo")
                .jsonPath("$.data.unit.symbol").isEqualTo("kg")
                .jsonPath("$.data.capacity").isEqualTo("204.500")
                .jsonPath("$.data.siteId").isEqualTo(SITE_ID.toString());

        verify(createStorageLocationUseCase).execute(new CreateStorageLocationCommand(ADMINISTRATOR, SITE_ID,
                new IdempotencyKeyValue(KEY), "Congelador 1", UNIT_ID, "204.5"));
    }

    @Test
    @DisplayName("FR-ORG-002: creating a storage location needs its key and its body")
    void createStorageLocationNeedsKeyAndBody() {
        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador 1\"," + UNIT_JSON + "\"capacity\":\"204\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(createStorageLocationUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002: one storage location is read from the active site; from another site it is 404")
    void findStorageLocationFromActiveSite() {
        when(findStorageLocationUseCase.execute(any()))
                .thenReturn(Mono.just(new FindStorageLocationResult(FREEZER, KILOGRAM)))
                .thenReturn(Mono.error(new StorageLocationNotFoundException(FREEZER_ID)));

        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATION, FREEZER_ID)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Congelador 1")
                .jsonPath("$.data.unit.symbol").isEqualTo("kg");
        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATION, FREEZER_ID)
                .header(ActiveSites.HEADER, OTHER_SITE_ID.toString())
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");

        verify(findStorageLocationUseCase).execute(new FindStorageLocationQuery(ADMINISTRATOR, SITE_ID, FREEZER_ID));
        verify(findStorageLocationUseCase).execute(
                new FindStorageLocationQuery(ADMINISTRATOR, OTHER_SITE_ID, FREEZER_ID));
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location id that is not a UUID answers INVALID_REQUEST")
    void findStorageLocationNeedsUuid() {
        client(ADMINISTRATOR).get().uri(OrganizationRouterRest.STORAGE_LOCATIONS + "/congelador-1")
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(findStorageLocationUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002, FR-CAT-004: the rules of the name, the capacity and the unit answer their stable codes")
    void storageRulesAnswerTheirCodes() {
        when(createStorageLocationUseCase.execute(any()))
                .thenReturn(Mono.error(new StorageLocationNameInvalidException()))
                .thenReturn(Mono.error(new StorageCapacityInvalidException()))
                .thenReturn(Mono.error(new StorageUnitInvalidException()));

        assertThat(new String[] {createStorageLocation(), createStorageLocation(), createStorageLocation()})
                .containsExactly("STORAGE_LOCATION_NAME_INVALID", "STORAGE_CAPACITY_INVALID", "STORAGE_UNIT_INVALID");
    }

    @ParameterizedTest(name = "FR-CAT-004: the unit {0} is not a UUID")
    @ValueSource(strings = {"\"KG\"", "\"kilogramo\"", "1"})
    @DisplayName("FR-CAT-004: a unit that is not a UUID answers INVALID_REQUEST before the use case")
    void unitMustBeUuid(String unit) {
        client(ADMINISTRATOR).post().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador 1\",\"unitId\":" + unit + ",\"capacity\":\"204\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(createStorageLocationUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002, FR-CAT-004: editing a storage location passes the active site, the data with the unit"
            + " and the version read")
    void updateStorageLocationAnswersSaved() {
        StorageLocation saved = new StorageLocation(FREEZER_ID, ORGANIZATION, SITE_ID,
                new StorageLocationNameValue("Congelador grande"), UNIT_ID,
                StorageCapacityValue.parse("250.5"), StorageLocationStatus.ACTIVE, 1);
        when(updateStorageLocationUseCase.execute(any()))
                .thenReturn(Mono.just(new UpdateStorageLocationResult(saved, KILOGRAM)));

        client(ADMINISTRATOR).put().uri(OrganizationRouterRest.STORAGE_LOCATION, FREEZER_ID)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador grande\"," + UNIT_JSON + "\"capacity\":\"250.5\",\"version\":0}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Congelador grande")
                .jsonPath("$.data.capacity").isEqualTo("250.500")
                .jsonPath("$.data.unit.id").isEqualTo(UNIT_ID.toString())
                .jsonPath("$.data.version").isEqualTo(1);

        verify(updateStorageLocationUseCase).execute(new UpdateStorageLocationCommand(ADMINISTRATOR, SITE_ID,
                FREEZER_ID, "Congelador grande", UNIT_ID, "250.5", 0));
    }

    @ParameterizedTest(name = "FR-ORG-002: the body {0} is malformed")
    @ValueSource(strings = {"{\"name\":\"Congelador\",\"capacity\":\"10\"}",
        "{\"name\":\"Congelador\",\"capacity\":\"10\",\"version\":-1}", ""})
    @DisplayName("FR-ORG-002: editing a storage location needs a body with a version that is not negative")
    void updateStorageLocationNeedsVersion(String body) {
        WebTestClient.RequestBodySpec request = client(ADMINISTRATOR).put()
                .uri(OrganizationRouterRest.STORAGE_LOCATION, FREEZER_ID)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .contentType(MediaType.APPLICATION_JSON);
        if (!body.isEmpty()) {
            request.bodyValue(body);
        }
        request.exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(updateStorageLocationUseCase);
    }

    @Test
    @DisplayName("FR-ORG-002: editing from another site is 404 and an old version is 409")
    void updateStorageLocationErrors() {
        when(updateStorageLocationUseCase.execute(any()))
                .thenReturn(Mono.error(new StorageLocationNotFoundException(FREEZER_ID)))
                .thenReturn(Mono.error(new OptimisticLockingFailureException("old version")));

        assertThat(new String[] {updateStorageLocation(OTHER_SITE_ID, 404), updateStorageLocation(SITE_ID, 409)})
                .containsExactly("RESOURCE_NOT_FOUND", "CONCURRENT_MODIFICATION");
    }

    @Test
    @DisplayName("FR-ORG-002: editing a storage location whose id is not a UUID answers INVALID_REQUEST")
    void updateStorageLocationNeedsUuid() {
        client(ADMINISTRATOR).put().uri(OrganizationRouterRest.STORAGE_LOCATIONS + "/congelador-1")
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador\",\"capacity\":\"10\",\"version\":0}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(updateStorageLocationUseCase);
    }

    private String updateStorageLocation(UUID siteId, int status) {
        return client(ADMINISTRATOR).put().uri(OrganizationRouterRest.STORAGE_LOCATION, FREEZER_ID)
                .header(ActiveSites.HEADER, siteId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador\",\"capacity\":\"10\",\"version\":0}")
                .exchange()
                .expectStatus().isEqualTo(status)
                .expectBody(String.class).returnResult().getResponseBody()
                .replaceAll(".*\"code\":\"([A-Z_]+)\".*", "$1");
    }

    private String createStorageLocation() {
        return client(ADMINISTRATOR).post().uri(OrganizationRouterRest.STORAGE_LOCATIONS)
                .header(ActiveSites.HEADER, SITE_ID.toString())
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Congelador 1\"," + UNIT_JSON + "\"capacity\":\"204\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).returnResult().getResponseBody()
                .replaceAll(".*\"code\":\"([A-Z_]+)\".*", "$1");
    }

    private String rename(int status) {
        return client(ADMINISTRATOR).put().uri(OrganizationRouterRest.SITE, SITE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Sede\",\"version\":0}")
                .exchange()
                .expectStatus().isEqualTo(status)
                .expectBody(String.class).returnResult().getResponseBody()
                .replaceAll(".*\"code\":\"([A-Z_]+)\".*", "$1");
    }

    /**
     * A client of the routes; its filter leaves the requester in the request as the session filter does,
     * or leaves nothing when there is no requester.
     */
    private WebTestClient client(RequesterValue requester) {
        WebFilter session = (exchange, chain) -> {
            if (requester != null) {
                Requesters.keep(exchange, requester);
            }
            return chain.filter(exchange);
        };
        return WebTestClient.bindToRouterFunction(new OrganizationRouterRest().organizationRoutes(handler))
                .webFilter(session)
                .handlerStrategies(HandlerStrategies.empty()
                        .codecs(codecs -> codecs.registerDefaults(true))
                        .exceptionHandler(new ApiErrorHandler(ServerCodecConfigurer.create())).build())
                .build();
    }
}
