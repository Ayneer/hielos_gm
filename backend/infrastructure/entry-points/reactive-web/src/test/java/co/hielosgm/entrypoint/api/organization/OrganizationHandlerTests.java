package co.hielosgm.entrypoint.api.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.shared.ApiErrorHandler;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.organization.createsite.CreateSiteCommand;
import co.hielosgm.usecase.organization.createsite.CreateSiteResult;
import co.hielosgm.usecase.organization.createsite.CreateSiteUseCase;
import co.hielosgm.usecase.organization.listsites.ListSitesQuery;
import co.hielosgm.usecase.organization.listsites.ListSitesUseCase;
import co.hielosgm.usecase.organization.renamesite.RenameSiteCommand;
import co.hielosgm.usecase.organization.renamesite.RenameSiteUseCase;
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
 * administrator. The use cases are doubles; a filter stands for the session filter.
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

    private final ListSitesUseCase listSitesUseCase = mock(ListSitesUseCase.class);
    private final CreateSiteUseCase createSiteUseCase = mock(CreateSiteUseCase.class);
    private final RenameSiteUseCase renameSiteUseCase = mock(RenameSiteUseCase.class);
    private final OrganizationHandler handler =
            new OrganizationHandler(listSitesUseCase, createSiteUseCase, renameSiteUseCase);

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
