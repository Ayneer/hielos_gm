package co.hielosgm.usecase.idempotency.applyidempotency;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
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
public record ApplyIdempotencyCommand(UUID organizationId, IdempotencyKeyValue key, String operation, Object request) {
}
