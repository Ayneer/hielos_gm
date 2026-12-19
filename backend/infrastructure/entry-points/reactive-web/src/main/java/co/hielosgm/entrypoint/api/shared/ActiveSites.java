package co.hielosgm.entrypoint.api.shared;

import java.util.UUID;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ServerWebInputException;

/**
 * FR-ORG-002: reads the active site of the request from the header {@value #HEADER} (ADR-011). The
 * handlers of every module with records by site pass it in the command, and the use case checks it with
 * {@code FindSiteUseCase}: a missing header is {@code ActiveSiteRequiredException}, raised by the
 * use case after the permission.
 */
public final class ActiveSites {

    /** Header that names the active site of the request. */
    public static final String HEADER = "X-Site-Id";

    private ActiveSites() {
    }

    /**
     * Returns the active site of the request, or {@code null} if the header is missing.
     *
     * @throws ServerWebInputException if the header is not a UUID
     */
    public static UUID siteId(ServerRequest request) {
        String value = request.headers().firstHeader(HEADER);
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The header " + HEADER + " must be a UUID");
        }
    }
}
