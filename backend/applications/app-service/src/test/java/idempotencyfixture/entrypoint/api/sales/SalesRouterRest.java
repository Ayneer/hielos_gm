package idempotencyfixture.entrypoint.api.sales;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Route of the sample module; {@link SalesHandler} serves it.
 */
@Configuration(proxyBeanMethods = false)
public class SalesRouterRest {

    @Bean
    RouterFunction<ServerResponse> salesFixtureRoutes(SalesHandler handler) {
        return route(POST("/api/v1/fixture/sales"), handler::register);
    }
}
