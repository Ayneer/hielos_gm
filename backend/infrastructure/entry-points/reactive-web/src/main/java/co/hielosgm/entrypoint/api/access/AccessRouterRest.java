package co.hielosgm.entrypoint.api.access;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * FR-ACC-002: the routes of the module {@code access}, served by {@link AccessHandler}. They work
 * without a session, because the user cannot sign in yet.
 */
@Configuration(proxyBeanMethods = false)
public class AccessRouterRest {

    /** Route to ask for a new password link. */
    public static final String PASSWORD_RECOVERY = "/api/v1/auth/password-recovery";

    /** Route to create or reset the password with a link. */
    public static final String PASSWORD_RESET = "/api/v1/auth/password-reset";

    /**
     * Declares the routes of the password links.
     */
    @Bean
    public RouterFunction<ServerResponse> accessRoutes(AccessHandler handler) {
        return route(POST(PASSWORD_RECOVERY), handler::requestPasswordRecovery)
                .andRoute(POST(PASSWORD_RESET), handler::resetPassword);
    }
}
