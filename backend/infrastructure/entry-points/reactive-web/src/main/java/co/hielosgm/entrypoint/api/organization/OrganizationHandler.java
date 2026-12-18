package co.hielosgm.entrypoint.api.organization;

import co.hielosgm.entrypoint.api.organization.request.SiteRequest;
import co.hielosgm.entrypoint.api.organization.request.SiteUpdateRequest;
import co.hielosgm.entrypoint.api.organization.response.SiteResponse;
import co.hielosgm.entrypoint.api.shared.ApiResponse;
import co.hielosgm.entrypoint.api.shared.RequestHeaders;
import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.usecase.organization.createsite.CreateSiteCommand;
import co.hielosgm.usecase.organization.createsite.CreateSiteUseCase;
import co.hielosgm.usecase.organization.listsites.ListSitesQuery;
import co.hielosgm.usecase.organization.listsites.ListSitesUseCase;
import co.hielosgm.usecase.organization.renamesite.RenameSiteCommand;
import co.hielosgm.usecase.organization.renamesite.RenameSiteUseCase;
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
 */
@Component
public class OrganizationHandler {

    private static final String SITE_ID = "siteId";

    private final ListSitesUseCase listSitesUseCase;
    private final CreateSiteUseCase createSiteUseCase;
    private final RenameSiteUseCase renameSiteUseCase;

    public OrganizationHandler(ListSitesUseCase listSitesUseCase, CreateSiteUseCase createSiteUseCase,
            RenameSiteUseCase renameSiteUseCase) {
        this.listSitesUseCase = listSitesUseCase;
        this.createSiteUseCase = createSiteUseCase;
        this.renameSiteUseCase = renameSiteUseCase;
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
                                body.name(), requiredVersion(body))))
                .flatMap(renameSiteUseCase::execute)
                .flatMap(site -> ServerResponse.ok().bodyValue(ApiResponse.of(SiteResponse.from(site))));
    }

    private static <T> Mono<T> body(ServerRequest request, Class<T> type) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")));
    }

    private static UUID siteId(ServerRequest request) {
        try {
            return UUID.fromString(request.pathVariable(SITE_ID));
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The site id must be a UUID");
        }
    }

    private static long requiredVersion(SiteUpdateRequest body) {
        if (body.version() == null || body.version() < 0) {
            throw new ServerWebInputException("The version is required and is never negative");
        }
        return body.version();
    }
}
