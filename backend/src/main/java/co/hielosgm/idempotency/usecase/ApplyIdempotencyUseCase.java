package co.hielosgm.idempotency.usecase;

import co.hielosgm.idempotency.model.IdempotencyKeyReusedException;
import co.hielosgm.idempotency.model.IdempotencyRecord;
import co.hielosgm.idempotency.model.StoredOutcome;
import co.hielosgm.idempotency.port.in.ApplyIdempotencyCommand;
import co.hielosgm.idempotency.port.in.ApplyIdempotencyInPort;
import co.hielosgm.idempotency.port.out.IdempotencyRecordRepositoryPort;
import co.hielosgm.idempotency.port.out.RequestFingerprintPort;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * NFR-DATA-003: runs an operation at most once per organization and key.
 *
 * <p>
 * It joins the transaction of the use case that calls it. First it claims the
 * key; the claim
 * waits while another transaction holds the same key. The request that gets the
 * key runs the
 * operation and saves its result in the same transaction, so a failure undoes
 * the key too and the
 * retry runs again. A request that finds the key already confirmed does not run
 * the operation: it
 * returns the saved result when it is the same request, or fails when the key
 * was reused.
 */
@Component
@Transactional
public class ApplyIdempotencyUseCase implements ApplyIdempotencyInPort {

    private final IdempotencyRecordRepositoryPort records;
    private final RequestFingerprintPort fingerprints;

    public ApplyIdempotencyUseCase(IdempotencyRecordRepositoryPort records, RequestFingerprintPort fingerprints) {
        this.records = records;
        this.fingerprints = fingerprints;
    }

    @Override
    public <T> Mono<T> execute(ApplyIdempotencyCommand command, Class<T> resultType, Supplier<Mono<T>> operation) {
        return Mono.fromSupplier(() -> new IdempotencyRecord(command.organizationId(), command.key(),
                command.operation(), fingerprints.fingerprint(command.request())))
                .flatMap(record -> records.claim(record)
                        .flatMap(claimed -> claimed ? runAndSave(record, operation) : replay(record, resultType)));
    }

    private <T> Mono<T> runAndSave(IdempotencyRecord record, Supplier<Mono<T>> operation) {
        return Mono.defer(operation)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(result -> records.complete(record, result.orElse(null)).then(Mono.justOrEmpty(result)));
    }

    private <T> Mono<T> replay(IdempotencyRecord record, Class<T> resultType) {
        return records.find(record, resultType)
                .switchIfEmpty(Mono.error(() -> new IllegalStateException(
                        "The idempotency key " + record.key().value() + " was claimed but cannot be read")))
                .flatMap(stored -> sameRequest(record, stored)
                        ? Mono.justOrEmpty(stored.result())
                        : Mono.error(new IdempotencyKeyReusedException(record.key())));
    }

    private static boolean sameRequest(IdempotencyRecord record, StoredOutcome<?> stored) {
        return record.sameRequestAs(stored.record());
    }
}
