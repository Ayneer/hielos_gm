package co.hielosgm.entrypoint.api.catalog;

import co.hielosgm.entrypoint.api.catalog.request.MeasurementUnitRequest;
import co.hielosgm.entrypoint.api.catalog.request.MeasurementUnitUpdateRequest;
import co.hielosgm.entrypoint.api.catalog.response.MeasurementUnitResponse;
import co.hielosgm.entrypoint.api.shared.ApiResponse;
import co.hielosgm.entrypoint.api.shared.RequestHeaders;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.deletemeasurementunit.DeleteMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.deletemeasurementunit.DeleteMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitQuery;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitUseCase;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsQuery;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsUseCase;
import co.hielosgm.usecase.catalog.updatemeasurementunit.UpdateMeasurementUnitCommand;
import co.hielosgm.usecase.catalog.updatemeasurementunit.UpdateMeasurementUnitUseCase;
import java.net.URI;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: serves the routes of {@link CatalogRouterRest}. It takes the requester that the session
 * filter left in the request ({@link Requesters}), reads the body and calls the use case, which checks
 * that the requester is the administrator. The errors are answered by {@code ApiErrorHandler}.
 */
@Component
public class CatalogHandler {

    private static final String MEASUREMENT_UNIT_ID = "measurementUnitId";

    private final ListMeasurementUnitsUseCase listMeasurementUnitsUseCase;
    private final CreateMeasurementUnitUseCase createMeasurementUnitUseCase;
    private final FindMeasurementUnitUseCase findMeasurementUnitUseCase;
    private final UpdateMeasurementUnitUseCase updateMeasurementUnitUseCase;
    private final DeleteMeasurementUnitUseCase deleteMeasurementUnitUseCase;

    public CatalogHandler(ListMeasurementUnitsUseCase listMeasurementUnitsUseCase,
            CreateMeasurementUnitUseCase createMeasurementUnitUseCase,
            FindMeasurementUnitUseCase findMeasurementUnitUseCase,
            UpdateMeasurementUnitUseCase updateMeasurementUnitUseCase,
            DeleteMeasurementUnitUseCase deleteMeasurementUnitUseCase) {
        this.listMeasurementUnitsUseCase = listMeasurementUnitsUseCase;
        this.createMeasurementUnitUseCase = createMeasurementUnitUseCase;
        this.findMeasurementUnitUseCase = findMeasurementUnitUseCase;
        this.updateMeasurementUnitUseCase = updateMeasurementUnitUseCase;
        this.deleteMeasurementUnitUseCase = deleteMeasurementUnitUseCase;
    }

    /**
     * Answers 200 with the units of the organization in {@code data} (ADR-010).
     */
    public Mono<ServerResponse> listMeasurementUnits(ServerRequest request) {
        return Mono.fromSupplier(() -> new ListMeasurementUnitsQuery(Requesters.require(request.exchange())))
                .flatMap(query -> listMeasurementUnitsUseCase.execute(query).map(MeasurementUnitResponse::from)
                        .collectList())
                .flatMap(units -> ServerResponse.ok().bodyValue(ApiResponse.of(units)));
    }

    /**
     * Creates the unit of the body once per {@code Idempotency-Key} and answers 201 with it.
     */
    public Mono<ServerResponse> createMeasurementUnit(ServerRequest request) {
        return Mono.fromSupplier(() -> new IdempotencyKeyValue(
                        RequestHeaders.requiredUuid(request, IdempotencyKeyValue.HEADER)))
                .flatMap(key -> body(request, MeasurementUnitRequest.class)
                        .map(body -> new CreateMeasurementUnitCommand(Requesters.require(request.exchange()), key,
                                body.name(), body.symbol())))
                .flatMap(createMeasurementUnitUseCase::execute)
                .map(MeasurementUnitResponse::from)
                .flatMap(unit -> ServerResponse.created(
                                URI.create(CatalogRouterRest.MEASUREMENT_UNITS + "/" + unit.id()))
                        .bodyValue(ApiResponse.of(unit)));
    }

    /**
     * Answers 200 with the unit of the path, only if it is of the organization.
     */
    public Mono<ServerResponse> findMeasurementUnit(ServerRequest request) {
        return Mono.fromSupplier(() -> new FindMeasurementUnitQuery(Requesters.require(request.exchange()),
                        unitId(request)))
                .flatMap(findMeasurementUnitUseCase::execute)
                .flatMap(unit -> ServerResponse.ok().bodyValue(ApiResponse.of(MeasurementUnitResponse.from(unit))));
    }

    /**
     * Saves the new name, symbol and state of the unit of the path, in the version that the body says,
     * and answers 200 with the saved unit.
     */
    public Mono<ServerResponse> updateMeasurementUnit(ServerRequest request) {
        return Mono.fromSupplier(() -> unitId(request))
                .flatMap(id -> body(request, MeasurementUnitUpdateRequest.class)
                        .map(body -> new UpdateMeasurementUnitCommand(Requesters.require(request.exchange()), id,
                                body.name(), body.symbol(), requiredStatus(body.status()),
                                requiredVersion(body.version()))))
                .flatMap(updateMeasurementUnitUseCase::execute)
                .flatMap(unit -> ServerResponse.ok().bodyValue(ApiResponse.of(MeasurementUnitResponse.from(unit))));
    }

    /**
     * Deletes the unit of the path if no record uses it and answers 204 without body.
     */
    public Mono<ServerResponse> deleteMeasurementUnit(ServerRequest request) {
        return Mono.fromSupplier(() -> new DeleteMeasurementUnitCommand(Requesters.require(request.exchange()),
                        unitId(request)))
                .flatMap(command -> deleteMeasurementUnitUseCase.execute(command)
                        .then(ServerResponse.noContent().build()));
    }

    private static <T> Mono<T> body(ServerRequest request, Class<T> type) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")));
    }

    private static UUID unitId(ServerRequest request) {
        try {
            return UUID.fromString(request.pathVariable(MEASUREMENT_UNIT_ID));
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The " + MEASUREMENT_UNIT_ID + " must be a UUID");
        }
    }

    private static MeasurementUnitStatus requiredStatus(String status) {
        try {
            return MeasurementUnitStatus.valueOf(String.valueOf(status));
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The status must be ACTIVE or INACTIVE");
        }
    }

    private static long requiredVersion(Long version) {
        if (version == null || version < 0) {
            throw new ServerWebInputException("The version is required and is never negative");
        }
        return version;
    }
}
