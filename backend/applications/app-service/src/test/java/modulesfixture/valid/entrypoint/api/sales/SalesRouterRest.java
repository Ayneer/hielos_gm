package modulesfixture.valid.entrypoint.api.sales;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Routes of the sample module.
 */
public class SalesRouterRest {

    public RouterFunction<ServerResponse> salesRoutes(SalesHandler handler) {
        return route(POST("/api/sales"), handler::register).andRoute(POST("/api/stock/{productId}"),
                handler::reserve);
    }
}
