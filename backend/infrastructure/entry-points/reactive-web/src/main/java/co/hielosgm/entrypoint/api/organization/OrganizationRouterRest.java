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
 * need a session, checked by the session filter of the access module (ADR-009).
 */
@Configuration(proxyBeanMethods = false)
public class OrganizationRouterRest {

    /** Route of the sites of the organization: list and create. */
    public static final String SITES = "/api/v1/sites";

    /** Route of one site: edit. */
    public static final String SITE = SITES + "/{siteId}";

    /**
     * Declares the routes of the sites.
     */
    @Bean
    public RouterFunction<ServerResponse> organizationRoutes(OrganizationHandler handler) {
        return route(GET(SITES), handler::listSites)
                .andRoute(POST(SITES), handler::createSite)
                .andRoute(PUT(SITE), handler::renameSite);
    }
}
