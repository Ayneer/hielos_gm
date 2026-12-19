package co.hielosgm.entrypoint.api.catalog;

import static org.springframework.web.reactive.function.server.RequestPredicates.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.PUT;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * FR-CAT-004: the routes of the module {@code catalog}, served by {@link CatalogHandler}. They need a
 * session, checked by the session filter of the access module (ADR-009). The measurement units belong to
 * the organization, not to a site, so they do not use the header {@code X-Site-Id}.
 */
@Configuration(proxyBeanMethods = false)
public class CatalogRouterRest {

    /** Route of the measurement units of the organization: list and create. */
    public static final String MEASUREMENT_UNITS = "/api/v1/measurement-units";

    /** Route of one measurement unit: read, edit and delete. */
    public static final String MEASUREMENT_UNIT = MEASUREMENT_UNITS + "/{measurementUnitId}";

    /**
     * Declares the routes of the measurement units.
     */
    @Bean
    public RouterFunction<ServerResponse> catalogRoutes(CatalogHandler handler) {
        return route(GET(MEASUREMENT_UNITS), handler::listMeasurementUnits)
                .andRoute(POST(MEASUREMENT_UNITS), handler::createMeasurementUnit)
                .andRoute(GET(MEASUREMENT_UNIT), handler::findMeasurementUnit)
                .andRoute(PUT(MEASUREMENT_UNIT), handler::updateMeasurementUnit)
                .andRoute(DELETE(MEASUREMENT_UNIT), handler::deleteMeasurementUnit);
    }
}
