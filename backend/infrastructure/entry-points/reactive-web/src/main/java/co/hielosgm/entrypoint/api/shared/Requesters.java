package co.hielosgm.entrypoint.api.shared;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.Optional;
import org.springframework.web.server.ServerWebExchange;

/**
 * FR-ORG-003: who makes the request, as the session filter of the access module left it (ADR-009).
 *
 * <p>The filter keeps a {@link RequesterValue} in the attributes of each request, which live only while
 * that request lasts. The handlers of every module read it here, so that none of them depends on the
 * access module.
 */
public final class Requesters {

    /** Name of the attribute of the request that holds the requester. */
    public static final String ATTRIBUTE = Requesters.class.getName() + ".requester";

    private Requesters() {
    }

    /**
     * Leaves the requester in the request.
     */
    public static void keep(ServerWebExchange exchange, RequesterValue requester) {
        exchange.getAttributes().put(ATTRIBUTE, requester);
    }

    /**
     * Returns the requester of the request. Every protected route passes the session filter, so a
     * missing requester is a bug and the API answers it as an unexpected error.
     *
     * @throws IllegalStateException if the request did not pass the session filter
     */
    public static RequesterValue require(ServerWebExchange exchange) {
        return current(exchange).orElseThrow(
                () -> new IllegalStateException("The request did not pass the session filter"));
    }

    /**
     * Returns the requester of the request, or nothing if the request did not pass the session filter.
     */
    public static Optional<RequesterValue> current(ServerWebExchange exchange) {
        return Optional.ofNullable(exchange.getAttribute(ATTRIBUTE));
    }
}
