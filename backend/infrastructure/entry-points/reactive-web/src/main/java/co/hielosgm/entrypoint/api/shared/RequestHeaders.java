package co.hielosgm.entrypoint.api.shared;

import java.util.UUID;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ServerWebInputException;

/**
 * NFR-DATA-003: reads the headers that the routes require, such as {@code Idempotency-Key}. A missing or
 * malformed header is a malformed request, which the API answers with 400 {@code INVALID_REQUEST}.
 */
public final class RequestHeaders {

    private RequestHeaders() {
    }

    /**
     * Returns the header as a UUID.
     *
     * @throws ServerWebInputException if the header is missing or is not a UUID
     */
    public static UUID requiredUuid(ServerRequest request, String name) {
        String value = request.headers().firstHeader(name);
        if (value == null) {
            throw new ServerWebInputException("The header " + name + " is required");
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The header " + name + " must be a UUID");
        }
    }
}
