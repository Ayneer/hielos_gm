package co.hielosgm.entrypoint.api.access;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * FR-ACC-002: the routes of the module {@code access}, served by {@link AccessHandler}. The password
 * links work without a session, because the user cannot sign in yet, and so do the sign-in of
 * FR-ACC-001, which opens it, and the sign-out of FR-ACC-003, which closes it. FR-ACC-003: the current
 * session needs one, checked by {@link SessionWebFilter}.
 */
@Configuration(proxyBeanMethods = false)
public class AccessRouterRest {

    /** Route to ask for a new password link. */
    public static final String PASSWORD_RECOVERY = "/api/v1/auth/password-recovery";

    /** Route to create or reset the password with a link. */
    public static final String PASSWORD_RESET = "/api/v1/auth/password-reset";

    /** Route to sign in with email and password (FR-ACC-001). */
    public static final String SIGN_IN = "/api/v1/auth/login";

    /** Route to close the session (FR-ACC-003). */
    public static final String SIGN_OUT = "/api/v1/auth/logout";

    /** Route to read the session in force, for example after reloading the page (FR-ACC-003). */
    public static final String CURRENT_SESSION = "/api/v1/auth/session";

    /**
     * Declares the routes of the password links and of the session.
     */
    @Bean
    public RouterFunction<ServerResponse> accessRoutes(AccessHandler handler) {
        return route(POST(PASSWORD_RECOVERY), handler::requestPasswordRecovery)
                .andRoute(POST(PASSWORD_RESET), handler::resetPassword)
                .andRoute(POST(SIGN_IN), handler::signIn)
                .andRoute(POST(SIGN_OUT), handler::signOut)
                .andRoute(GET(CURRENT_SESSION), handler::findCurrentSession);
    }
}
