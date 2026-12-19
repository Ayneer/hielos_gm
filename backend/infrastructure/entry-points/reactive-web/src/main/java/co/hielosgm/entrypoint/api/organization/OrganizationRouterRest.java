package co.hielosgm.entrypoint.api.organization;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.PUT;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * FR-ORG-003: the routes of the module {@code organization}, served by {@link OrganizationHandler}. They
 * need a session, checked by the session filter of the access module (ADR-009). FR-ORG-002: the routes
 * of the storage locations also need the active site in the header {@code X-Site-Id} (ADR-011).
 */
@Configuration(proxyBeanMethods = false)
public class OrganizationRouterRest {

    /** Route of the sites of the organization: list and create. */
    public static final String SITES = "/api/v1/sites";

    /** Route of one site: edit. */
    public static final String SITE = SITES + "/{siteId}";

    /** FR-ORG-002: route of the storage locations of the active site: list and create. */
    public static final String STORAGE_LOCATIONS = "/api/v1/storage-locations";

    /** FR-ORG-002: route of one storage location of the active site: read and edit. */
    public static final String STORAGE_LOCATION = STORAGE_LOCATIONS + "/{storageLocationId}";

    /**
     * Declares the routes of the sites and, FR-ORG-002, of the storage locations of the active site.
     */
    @Bean
    public RouterFunction<ServerResponse> organizationRoutes(OrganizationHandler handler) {
        return route(GET(SITES), handler::listSites)
                .andRoute(POST(SITES), handler::createSite)
                .andRoute(PUT(SITE), handler::renameSite)
                .andRoute(GET(STORAGE_LOCATIONS), handler::listStorageLocations)
                .andRoute(POST(STORAGE_LOCATIONS), handler::createStorageLocation)
                .andRoute(GET(STORAGE_LOCATION), handler::findStorageLocation)
                .andRoute(PUT(STORAGE_LOCATION), handler::updateStorageLocation);
    }
}
