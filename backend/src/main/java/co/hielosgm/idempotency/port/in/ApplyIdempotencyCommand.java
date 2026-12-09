package co.hielosgm.idempotency.port.in;

import co.hielosgm.idempotency.model.IdempotencyKey;
import java.util.UUID;

/**
 * NFR-DATA-003: the data that identifies one attempt of an operation that creates effects.
 *
 * @param organizationId the organization of the user; keys are unique per organization
 * @param key the key sent by the frontend in the header {@code Idempotency-Key}
 * @param operation the name of the operation, for example {@code sales.register-sale}
 * @param request the data of the request, without the key; its fingerprint tells a retry from a
 *     different request
 */
public record ApplyIdempotencyCommand(UUID organizationId, IdempotencyKey key, String operation, Object request) {
}
