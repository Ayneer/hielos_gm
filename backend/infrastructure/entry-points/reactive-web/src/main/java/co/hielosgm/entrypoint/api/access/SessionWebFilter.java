package co.hielosgm.entrypoint.api.access;

import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionQuery;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionResult;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionUseCase;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-003: every route of the API needs a working session in the cookie {@value
 * AccessHandler#SESSION_COOKIE}, except the public routes of the access module (ADR-009).
 *
 * <p>It runs before the handlers: it reads the cookie, finds the session with
 * {@link FindCurrentSessionUseCase} and leaves it in the request for the handlers
 * ({@link #currentSession(ServerWebExchange)}). FR-ORG-003: it also leaves who asks, as a
 * {@link RequesterValue} that the handlers of any module read with {@link Requesters}. A request
 * without a working session fails with {@code SessionInvalidException}, which {@code ApiErrorHandler}
 * answers with 401, and never reaches its handler. Rejecting by default means that a new route needs a
 * session unless it is added to the public ones. The permissions of each route are of FR-ACC-007.
 */
@Component
public class SessionWebFilter implements WebFilter {

    /** Name of the attribute of the request that holds the session. */
    static final String CURRENT_SESSION = SessionWebFilter.class.getName() + ".currentSession";

    /** Start of every route of the API. */
    private static final String API = "/api/";

    /** Routes that work without a session: they open it, close it or create the password. */
    private static final Set<String> PUBLIC_ROUTES = Set.of(AccessRouterRest.SIGN_IN,
            AccessRouterRest.PASSWORD_RECOVERY, AccessRouterRest.PASSWORD_RESET, AccessRouterRest.SIGN_OUT);

    private final FindCurrentSessionUseCase findCurrentSessionUseCase;

    public SessionWebFilter(FindCurrentSessionUseCase findCurrentSessionUseCase) {
        this.findCurrentSessionUseCase = findCurrentSessionUseCase;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        if (!path.startsWith(API) || PUBLIC_ROUTES.contains(path)) {
            return chain.filter(exchange);
        }
        return findCurrentSessionUseCase.execute(new FindCurrentSessionQuery(sessionToken(exchange)))
                .flatMap(session -> {
                    exchange.getAttributes().put(CURRENT_SESSION, session);
                    Requesters.keep(exchange, requesterOf(session));
                    return chain.filter(exchange);
                });
    }

    /**
     * Returns the session that this filter left in the request, or nothing if the request did not pass
     * it.
     */
    public static Optional<FindCurrentSessionResult> currentSession(ServerWebExchange exchange) {
        return Optional.ofNullable(exchange.getAttribute(CURRENT_SESSION));
    }

    /**
     * FR-ORG-003: who asks, as other modules see it: the user, the organization and the roles of the
     * session as they are. Each use case decides which role it needs.
     */
    private static RequesterValue requesterOf(FindCurrentSessionResult session) {
        return new RequesterValue(session.user().id(), session.user().organizationId(), session.roles());
    }

    /**
     * The token of the session cookie, or {@code null} without the cookie.
     */
    static String sessionToken(ServerWebExchange exchange) {
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(AccessHandler.SESSION_COOKIE);
        return cookie == null ? null : cookie.getValue();
    }
}
