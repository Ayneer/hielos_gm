package co.hielosgm.entrypoint.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.shared.ApiErrorHandler;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitInUseException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameTakenException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolTakenException;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitResult;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.deletemeasurementunit.DeleteMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.deletemeasurementunit.DeleteMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitQuery;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsQuery;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsUseCase;
import co.hielosgm.usecase.catalog.updatemeasurementunit.UpdateMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.updatemeasurementunit.UpdateMeasurementUnitUseCase;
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
 * FR-CAT-004: the routes of the measurement units take the requester of the session, answer the unit in
 * {@code data} and turn the broken rules into their stable codes. The use cases are doubles; a filter
 * stands for the session filter.
 */
class CatalogHandlerTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID KEY = UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73");
    private static final UUID UNIT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
    private static final RequesterValue ADMINISTRATOR = new RequesterValue(USER, ORGANIZATION, List.of(
            new RoleAssignmentValue(RoleAssignmentValue.ADMINISTRATOR, RoleScope.ORGANIZATION, null)));
    private static final MeasurementUnit KILOGRAM = new MeasurementUnit(UNIT_ID, ORGANIZATION,
            new MeasurementUnitNameValue("Kilogramo"), new MeasurementUnitSymbolValue("kg"),
            MeasurementUnitStatus.ACTIVE, 2);

    private final ListMeasurementUnitsUseCase listUseCase = mock(ListMeasurementUnitsUseCase.class);
    private final CreateMeasurementUnitUseCase createUseCase = mock(CreateMeasurementUnitUseCase.class);
    private final FindMeasurementUnitUseCase findUseCase = mock(FindMeasurementUnitUseCase.class);
    private final UpdateMeasurementUnitUseCase updateUseCase = mock(UpdateMeasurementUnitUseCase.class);
    private final DeleteMeasurementUnitUseCase deleteUseCase = mock(DeleteMeasurementUnitUseCase.class);
    private final CatalogHandler handler = new CatalogHandler(listUseCase, createUseCase, findUseCase,
            updateUseCase, deleteUseCase);

    @Test
    @DisplayName("FR-CAT-004: the administrator reads the units of the organization in data, without a site")
    void listAnswersUnits() {
        when(listUseCase.execute(any())).thenReturn(Flux.just(KILOGRAM));

        client(ADMINISTRATOR).get().uri(CatalogRouterRest.MEASUREMENT_UNITS)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data[0].id").isEqualTo(UNIT_ID.toString())
                .jsonPath("$.data[0].name").isEqualTo("Kilogramo")
                .jsonPath("$.data[0].symbol").isEqualTo("kg")
                .jsonPath("$.data[0].status").isEqualTo("ACTIVE")
                .jsonPath("$.data[0].version").isEqualTo(2);

        verify(listUseCase).execute(new ListMeasurementUnitsQuery(ADMINISTRATOR));
    }

    @Test
    @DisplayName("FR-CAT-004: creating a unit answers 201 with the unit and its address")
    void createAnswersCreated() {
        when(createUseCase.execute(any())).thenReturn(Mono.just(
                new CreateMeasurementUnitResult(UNIT_ID, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0)));

        client(ADMINISTRATOR).post().uri(CatalogRouterRest.MEASUREMENT_UNITS)
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\" Kilogramo \",\"symbol\":\"kg\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location(CatalogRouterRest.MEASUREMENT_UNITS + "/" + UNIT_ID)
                .expectBody()
                .jsonPath("$.data.symbol").isEqualTo("kg")
                .jsonPath("$.data.status").isEqualTo("ACTIVE")
                .jsonPath("$.data.version").isEqualTo(0);

        verify(createUseCase).execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, new IdempotencyKeyValue(KEY),
                " Kilogramo ", "kg"));
    }

    @Test
    @DisplayName("FR-CAT-004: creating a unit needs its key and its body")
    void createNeedsKeyAndBody() {
        client(ADMINISTRATOR).post().uri(CatalogRouterRest.MEASUREMENT_UNITS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilogramo\",\"symbol\":\"kg\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client(ADMINISTRATOR).post().uri(CatalogRouterRest.MEASUREMENT_UNITS)
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(createUseCase);
    }

    @Test
    @DisplayName("FR-CAT-004: one unit is read by its id; one of another organization is 404")
    void findAnswersUnit() {
        when(findUseCase.execute(any())).thenReturn(Mono.just(KILOGRAM))
                .thenReturn(Mono.error(new MeasurementUnitNotFoundException(UNIT_ID)));

        client(ADMINISTRATOR).get().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.data.name").isEqualTo("Kilogramo");
        client(ADMINISTRATOR).get().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");

        verify(findUseCase, times(2)).execute(new FindMeasurementUnitQuery(ADMINISTRATOR, UNIT_ID));
    }

    @Test
    @DisplayName("FR-CAT-004: editing a unit passes its data, its state and the version read")
    void updateAnswersSaved() {
        MeasurementUnit saved = KILOGRAM.change(KILOGRAM.name(), KILOGRAM.symbol(), MeasurementUnitStatus.INACTIVE,
                3);
        when(updateUseCase.execute(any())).thenReturn(Mono.just(saved));

        client(ADMINISTRATOR).put().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilogramo\",\"symbol\":\"kg\",\"status\":\"INACTIVE\",\"version\":2}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.status").isEqualTo("INACTIVE")
                .jsonPath("$.data.version").isEqualTo(3);

        verify(updateUseCase).execute(new UpdateMeasurementUnitCommand(ADMINISTRATOR, UNIT_ID, "Kilogramo", "kg",
                MeasurementUnitStatus.INACTIVE, 2));
    }

    @ParameterizedTest(name = "FR-CAT-004: the body {0} is malformed")
    @ValueSource(strings = {"{\"name\":\"Kilo\",\"symbol\":\"kg\",\"status\":\"ACTIVE\"}",
        "{\"name\":\"Kilo\",\"symbol\":\"kg\",\"status\":\"ACTIVE\",\"version\":-1}",
        "{\"name\":\"Kilo\",\"symbol\":\"kg\",\"version\":0}",
        "{\"name\":\"Kilo\",\"symbol\":\"kg\",\"status\":\"DELETED\",\"version\":0}", ""})
    @DisplayName("FR-CAT-004: editing a unit needs a body with a known state and a version that is not negative")
    void updateNeedsStateAndVersion(String body) {
        WebTestClient.RequestBodySpec request = client(ADMINISTRATOR).put()
                .uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .contentType(MediaType.APPLICATION_JSON);
        if (!body.isEmpty()) {
            request.bodyValue(body);
        }
        request.exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(updateUseCase);
    }

    @Test
    @DisplayName("FR-CAT-004: deleting an unused unit answers 204 without body")
    void deleteAnswersNoContent() {
        when(deleteUseCase.execute(any())).thenReturn(Mono.empty());

        client(ADMINISTRATOR).delete().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        verify(deleteUseCase).execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, UNIT_ID));
    }

    @Test
    @DisplayName("FR-CAT-004: an id that is not a UUID answers INVALID_REQUEST on every route of one unit")
    void unitIdMustBeUuid() {
        String path = CatalogRouterRest.MEASUREMENT_UNITS + "/kilogramo";
        client(ADMINISTRATOR).get().uri(path).exchange()
                .expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client(ADMINISTRATOR).put().uri(path).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilo\",\"symbol\":\"kg\",\"status\":\"ACTIVE\",\"version\":0}").exchange()
                .expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client(ADMINISTRATOR).delete().uri(path).exchange()
                .expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        verifyNoInteractions(findUseCase, updateUseCase, deleteUseCase);
    }

    @Test
    @DisplayName("FR-CAT-004: the broken rules answer their stable codes")
    void brokenRulesAnswerTheirCodes() {
        when(createUseCase.execute(any()))
                .thenReturn(Mono.error(new MeasurementUnitNameInvalidException()))
                .thenReturn(Mono.error(new MeasurementUnitSymbolInvalidException()))
                .thenReturn(Mono.error(new MeasurementUnitNameTakenException()))
                .thenReturn(Mono.error(new MeasurementUnitSymbolTakenException()))
                .thenReturn(Mono.error(new AccessDeniedException()));
        when(updateUseCase.execute(any())).thenReturn(Mono.error(new OptimisticLockingFailureException("old")));
        when(deleteUseCase.execute(any())).thenReturn(Mono.error(new MeasurementUnitInUseException(UNIT_ID)));

        assertThat(new String[] {create(400), create(400), create(409), create(409), create(403)}).containsExactly(
                "MEASUREMENT_UNIT_NAME_INVALID", "MEASUREMENT_UNIT_SYMBOL_INVALID", "MEASUREMENT_UNIT_NAME_TAKEN",
                "MEASUREMENT_UNIT_SYMBOL_TAKEN", "ACCESS_DENIED");
        client(ADMINISTRATOR).put().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilo\",\"symbol\":\"kg\",\"status\":\"ACTIVE\",\"version\":0}").exchange()
                .expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("CONCURRENT_MODIFICATION");
        client(ADMINISTRATOR).delete().uri(CatalogRouterRest.MEASUREMENT_UNIT, UNIT_ID).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.code").isEqualTo("MEASUREMENT_UNIT_IN_USE")
                .jsonPath("$.detail").isEqualTo(
                        "Esta unidad la usa al menos un registro y no se puede eliminar. Puedes inhabilitarla.");
    }

    @Test
    @DisplayName("FR-CAT-004: a route without the session filter is an unexpected error")
    void routeWithoutFilterIsUnexpected() {
        client(null).get().uri(CatalogRouterRest.MEASUREMENT_UNITS).exchange()
                .expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("INTERNAL_ERROR");
        verifyNoInteractions(listUseCase);
    }

    private String create(int status) {
        return client(ADMINISTRATOR).post().uri(CatalogRouterRest.MEASUREMENT_UNITS)
                .header(IdempotencyKeyValue.HEADER, KEY.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Kilogramo\",\"symbol\":\"kg\"}")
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
        return WebTestClient.bindToRouterFunction(new CatalogRouterRest().catalogRoutes(handler))
                .webFilter(session)
                .handlerStrategies(HandlerStrategies.empty()
                        .codecs(codecs -> codecs.registerDefaults(true))
                        .exceptionHandler(new ApiErrorHandler(ServerCodecConfigurer.create())).build())
                .build();
    }
}
