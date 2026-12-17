package co.hielosgm.usecase.idempotency.applyidempotency;

import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import co.hielosgm.model.idempotency.gateways.repository.IdempotencyRecordRepository;
import co.hielosgm.model.idempotency.gateways.service.RequestFingerprintService;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * NFR-DATA-003: runs an operation that creates effects at most once per organization and key, and
 * gives every retry the original result.
 *
 * <p>Call it from the use case of the operation, inside its transaction: the key, the effects and
 * the result are confirmed together or not at all. First it claims the key; the claim waits while
 * another transaction holds the same key. The request that gets the key runs the operation and saves
 * its result in the same transaction, so a failure undoes the key too and the retry runs again. A
 * request that finds the key already confirmed does not run the operation: it returns the saved
 * result when it is the same request, or fails when the key was reused.
 */
@Transactional
public class ApplyIdempotencyUseCase {

    private final IdempotencyRecordRepository recordsRepository;
    private final RequestFingerprintService fingerprintsService;

    public ApplyIdempotencyUseCase(IdempotencyRecordRepository recordsRepository,
            RequestFingerprintService fingerprintsService) {
        this.recordsRepository = recordsRepository;
        this.fingerprintsService = fingerprintsService;
    }

    /**
     * Runs the operation the first time the key arrives and saves its result; afterwards returns the
     * saved result without running it again.
     *
     * @param command the organization, the key, the operation and its data
     * @param resultType the type of the result, to read the saved result back
     * @param operation the effects to create, run at most once per key
     * @param <T> the type of the result
     * @return the original result, or {@link IdempotencyKeyReusedException} when the key was used by a
     *     different request
     */
    public <T> Mono<T> execute(ApplyIdempotencyCommand command, Class<T> resultType, Supplier<Mono<T>> operation) {
        return Mono.fromSupplier(() -> new IdempotencyRecord(command.organizationId(), command.key(),
                command.operation(), fingerprintsService.fingerprint(command.request())))
                .flatMap(record -> recordsRepository.saveKeyIfAbsent(record)
                        .flatMap(claimed -> claimed ? runAndSave(record, operation) : replay(record, resultType)));
    }

    private <T> Mono<T> runAndSave(IdempotencyRecord record, Supplier<Mono<T>> operation) {
        return Mono.defer(operation)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(result -> recordsRepository.saveResult(record, result.orElse(null))
                        .then(Mono.justOrEmpty(result)));
    }

    private <T> Mono<T> replay(IdempotencyRecord record, Class<T> resultType) {
        return recordsRepository.findStoredOutcome(record, resultType)
                .switchIfEmpty(Mono.error(() -> new IllegalStateException(
                        "The idempotency key " + record.key().value() + " was claimed but cannot be read")))
                .flatMap(stored -> sameRequest(record, stored)
                        ? Mono.justOrEmpty(stored.result())
                        : Mono.error(new IdempotencyKeyReusedException(record.key())));
    }

    private static boolean sameRequest(IdempotencyRecord record, StoredOutcomeValue<?> stored) {
        return record.sameRequestAs(stored.record());
    }
}
