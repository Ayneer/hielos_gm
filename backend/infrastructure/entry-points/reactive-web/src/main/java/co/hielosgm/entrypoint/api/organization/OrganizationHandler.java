package co.hielosgm.entrypoint.api.organization;

import co.hielosgm.entrypoint.api.organization.request.SiteRequest;
import co.hielosgm.entrypoint.api.organization.request.SiteUpdateRequest;
import co.hielosgm.entrypoint.api.organization.request.StorageLocationRequest;
import co.hielosgm.entrypoint.api.organization.request.StorageLocationUpdateRequest;
import co.hielosgm.entrypoint.api.organization.response.SiteResponse;
import co.hielosgm.entrypoint.api.organization.response.StorageLocationResponse;
import co.hielosgm.entrypoint.api.shared.ActiveSites;
import co.hielosgm.entrypoint.api.shared.ApiResponse;
import co.hielosgm.entrypoint.api.shared.RequestHeaders;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.usecase.organization.createsite.CreateSiteCommand;
import co.hielosgm.usecase.organization.createsite.CreateSiteUseCase;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationCommand;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationUseCase;
import co.hielosgm.usecase.organization.findstoragelocation.FindStorageLocationQuery;
import co.hielosgm.usecase.organization.findstoragelocation.FindStorageLocationUseCase;
import co.hielosgm.usecase.organization.listsites.ListSitesQuery;
import co.hielosgm.usecase.organization.listsites.ListSitesUseCase;
import co.hielosgm.usecase.organization.liststoragelocations.ListStorageLocationsQuery;
import co.hielosgm.usecase.organization.liststoragelocations.ListStorageLocationsUseCase;
import co.hielosgm.usecase.organization.renamesite.RenameSiteCommand;
import co.hielosgm.usecase.organization.renamesite.RenameSiteUseCase;
import co.hielosgm.usecase.organization.updatestoragelocation.UpdateStorageLocationCommand;
import co.hielosgm.usecase.organization.updatestoragelocation.UpdateStorageLocationUseCase;
import java.net.URI;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: serves the routes of {@link OrganizationRouterRest}. It takes the requester that the
 * session filter left in the request ({@link Requesters}), reads the body and calls the use case, which
 * checks that the requester is the administrator. The errors are answered by {@code ApiErrorHandler}.
 * FR-ORG-002: the routes of the storage locations also pass the active site of the request
 * ({@link ActiveSites}), which the use case checks.
 */
@Component
public class OrganizationHandler {

    private static final String SITE_ID = "siteId";
    private static final String STORAGE_LOCATION_ID = "storageLocationId";

    private final ListSitesUseCase listSitesUseCase;
    private final CreateSiteUseCase createSiteUseCase;
    private final RenameSiteUseCase renameSiteUseCase;
    private final ListStorageLocationsUseCase listStorageLocationsUseCase;
    private final CreateStorageLocationUseCase createStorageLocationUseCase;
    private final FindStorageLocationUseCase findStorageLocationUseCase;
    private final UpdateStorageLocationUseCase updateStorageLocationUseCase;

    public OrganizationHandler(ListSitesUseCase listSitesUseCase, CreateSiteUseCase createSiteUseCase,
            RenameSiteUseCase renameSiteUseCase, ListStorageLocationsUseCase listStorageLocationsUseCase,
            CreateStorageLocationUseCase createStorageLocationUseCase,
            FindStorageLocationUseCase findStorageLocationUseCase,
            UpdateStorageLocationUseCase updateStorageLocationUseCase) {
        this.listSitesUseCase = listSitesUseCase;
        this.createSiteUseCase = createSiteUseCase;
        this.renameSiteUseCase = renameSiteUseCase;
        this.listStorageLocationsUseCase = listStorageLocationsUseCase;
        this.createStorageLocationUseCase = createStorageLocationUseCase;
        this.findStorageLocationUseCase = findStorageLocationUseCase;
        this.updateStorageLocationUseCase = updateStorageLocationUseCase;
    }

    /**
     * Answers 200 with the sites of the organization in {@code data} (ADR-010).
     */
    public Mono<ServerResponse> listSites(ServerRequest request) {
        return Mono.fromSupplier(() -> new ListSitesQuery(Requesters.require(request.exchange())))
                .flatMap(query -> listSitesUseCase.execute(query).map(SiteResponse::from).collectList())
                .flatMap(sites -> ServerResponse.ok().bodyValue(ApiResponse.of(sites)));
    }

    /**
     * Creates the site of the body once per {@code Idempotency-Key} and answers 201 with it.
     */
    public Mono<ServerResponse> createSite(ServerRequest request) {
        return Mono.fromSupplier(() -> new IdempotencyKeyValue(
                        RequestHeaders.requiredUuid(request, IdempotencyKeyValue.HEADER)))
                .flatMap(key -> body(request, SiteRequest.class)
                        .map(body -> new CreateSiteCommand(Requesters.require(request.exchange()), key, body.name())))
                .flatMap(createSiteUseCase::execute)
                .map(SiteResponse::from)
                .flatMap(site -> ServerResponse.created(URI.create(OrganizationRouterRest.SITES + "/" + site.id()))
                        .bodyValue(ApiResponse.of(site)));
    }

    /**
     * Saves the new name of the site of the path, in the version that the body says, and answers 200
     * with the saved site.
     */
    public Mono<ServerResponse> renameSite(ServerRequest request) {
        return Mono.fromSupplier(() -> siteId(request))
                .flatMap(siteId -> body(request, SiteUpdateRequest.class)
                        .map(body -> new RenameSiteCommand(Requesters.require(request.exchange()), siteId,
                                body.name(), requiredVersion(body.version()))))
                .flatMap(renameSiteUseCase::execute)
                .flatMap(site -> ServerResponse.ok().bodyValue(ApiResponse.of(SiteResponse.from(site))));
    }

    /**
     * FR-ORG-002: answers 200 with the storage locations of the active site in {@code data} (ADR-010).
     */
    public Mono<ServerResponse> listStorageLocations(ServerRequest request) {
        return Mono.fromSupplier(() -> new ListStorageLocationsQuery(Requesters.require(request.exchange()),
                        ActiveSites.siteId(request)))
                .flatMap(query -> listStorageLocationsUseCase.execute(query)
                        .map(result -> StorageLocationResponse.from(result.location(), result.unit()))
                        .collectList())
                .flatMap(locations -> ServerResponse.ok().bodyValue(ApiResponse.of(locations)));
    }

    /**
     * FR-ORG-002: creates the storage location of the body in the active site once per
     * {@code Idempotency-Key} and answers 201 with it.
     */
    public Mono<ServerResponse> createStorageLocation(ServerRequest request) {
        return Mono.fromSupplier(() -> new IdempotencyKeyValue(
                        RequestHeaders.requiredUuid(request, IdempotencyKeyValue.HEADER)))
                .flatMap(key -> body(request, StorageLocationRequest.class)
                        .map(body -> new CreateStorageLocationCommand(Requesters.require(request.exchange()),
                                ActiveSites.siteId(request), key, body.name(), body.unitId(), body.capacity())))
                .flatMap(createStorageLocationUseCase::execute)
                .map(StorageLocationResponse::from)
                .flatMap(location -> ServerResponse.created(
                                URI.create(OrganizationRouterRest.STORAGE_LOCATIONS + "/" + location.id()))
                        .bodyValue(ApiResponse.of(location)));
    }

    /**
     * FR-ORG-002: answers 200 with the storage location of the path, only if it is of the active site.
     */
    public Mono<ServerResponse> findStorageLocation(ServerRequest request) {
        return Mono.fromSupplier(() -> new FindStorageLocationQuery(Requesters.require(request.exchange()),
                        ActiveSites.siteId(request), uuid(request, STORAGE_LOCATION_ID)))
                .flatMap(findStorageLocationUseCase::execute)
                .flatMap(result -> ServerResponse.ok()
                        .bodyValue(ApiResponse.of(StorageLocationResponse.from(result.location(), result.unit()))));
    }

    /**
     * FR-ORG-002: saves the new name and capacity of the storage location of the path, and FR-CAT-004 its
     * unit, only if it is of the active site and in the version that the body says, and answers 200 with
     * the saved one.
     */
    public Mono<ServerResponse> updateStorageLocation(ServerRequest request) {
        return Mono.fromSupplier(() -> uuid(request, STORAGE_LOCATION_ID))
                .flatMap(id -> body(request, StorageLocationUpdateRequest.class)
                        .map(body -> new UpdateStorageLocationCommand(Requesters.require(request.exchange()),
                                ActiveSites.siteId(request), id, body.name(), body.unitId(), body.capacity(),
                                requiredVersion(body.version()))))
                .flatMap(updateStorageLocationUseCase::execute)
                .flatMap(result -> ServerResponse.ok()
                        .bodyValue(ApiResponse.of(StorageLocationResponse.from(result.location(), result.unit()))));
    }

    private static <T> Mono<T> body(ServerRequest request, Class<T> type) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")));
    }

    private static UUID siteId(ServerRequest request) {
        return uuid(request, SITE_ID);
    }

    private static UUID uuid(ServerRequest request, String variable) {
        try {
            return UUID.fromString(request.pathVariable(variable));
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The " + variable + " must be a UUID");
        }
    }

    private static long requiredVersion(Long version) {
        if (version == null || version < 0) {
            throw new ServerWebInputException("The version is required and is never negative");
        }
        return version;
    }
}
