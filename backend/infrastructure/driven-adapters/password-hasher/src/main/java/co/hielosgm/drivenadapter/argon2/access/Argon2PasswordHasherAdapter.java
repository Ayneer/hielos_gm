package co.hielosgm.drivenadapter.argon2.access;

import co.hielosgm.model.access.value.RawPasswordValue;
import co.hielosgm.model.access.gateways.service.PasswordHasherService;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * NFR-SEC-001: hashes passwords with Argon2id and the minimum parameters of OWASP (ADR-003).
 *
 * <p>The hash keeps the algorithm, its parameters and the salt, so the parameters can be raised
 * later without breaking the stored hashes. Hashing takes tens of milliseconds of CPU and reads the
 * system random source, so it runs on the boundedElastic scheduler, never on the event loop.
 */
@Component
public class Argon2PasswordHasherAdapter implements PasswordHasherService {

    /** Bytes of the random salt of each hash. */
    static final int SALT_LENGTH = 16;
    /** Bytes of the hash. */
    static final int HASH_LENGTH = 32;
    /** Threads per hash. */
    static final int PARALLELISM = 1;
    /** Memory per hash, in KiB: 19 MiB. */
    static final int MEMORY_KIB = 19 * 1024;
    /** Passes over the memory. */
    static final int ITERATIONS = 2;

    private final Argon2PasswordEncoder encoder =
            new Argon2PasswordEncoder(SALT_LENGTH, HASH_LENGTH, PARALLELISM, MEMORY_KIB, ITERATIONS);

    @Override
    public Mono<String> hashPassword(RawPasswordValue password) {
        if (password == null) {
            return Mono.error(new IllegalArgumentException("A password is required to hash it"));
        }
        return Mono.fromCallable(() -> encoder.encode(password.value()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Boolean> passwordMatchesHash(RawPasswordValue password, String passwordHash) {
        if (password == null) {
            return Mono.error(new IllegalArgumentException("A password is required to check it"));
        }
        return Mono.fromCallable(() -> encoder.matches(password.value(), passwordHash))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
