package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ServiceLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.blockhound.BlockingOperationError;
import reactor.blockhound.integration.BlockHoundIntegration;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

/**
 * NFR-DATA-002: BlockHound allows only the SCRAM nonce of the PostgreSQL login and still rejects
 * every other blocking call.
 *
 * <p>On Linux, {@link SecureRandom} reads {@code /dev/urandom} with a file read, which BlockHound
 * reports. A random generator that sleeps stands in for that read, so the tests give the same
 * result on Windows and on Linux.
 */
class BlockHoundAllowancesTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @Test
    @DisplayName("NFR-DATA-002: the BlockHound allowances of the tests are registered")
    void allowancesAreRegistered() {
        assertThat(ServiceLoader.load(BlockHoundIntegration.class).stream().map(provider -> provider.type().getName()))
                .contains("co.hielosgm.ScramBlockHoundIntegration");
    }

    @Test
    @DisplayName("NFR-DATA-002: a blocking read of random bytes inside the SCRAM nonce is allowed")
    void scramNonceMayReadRandomBytes() throws ReflectiveOperationException {
        Method nonce = Class.forName("com.ongres.scram.common.ScramFunctions")
                .getMethod("nonce", int.class, SecureRandom.class);
        Mono<Object> login = Mono.fromCallable(() -> nonce.invoke(null, 24, new BlockingRandom()))
                .subscribeOn(Schedulers.parallel());

        StepVerifier.create(login)
                .assertNext(value -> assertThat(value).asString().hasSize(24))
                .expectComplete()
                .verify(TIMEOUT);
    }

    @Test
    @DisplayName("NFR-DATA-002: the same blocking read outside the SCRAM nonce is still rejected")
    void sameReadOutsideScramIsRejected() {
        Mono<Integer> random = Mono.fromCallable(() -> new BlockingRandom().nextInt(10))
                .subscribeOn(Schedulers.parallel());

        StepVerifier.create(random)
                .expectError(BlockingOperationError.class)
                .verify(TIMEOUT);
    }

    /**
     * Random generator that blocks like {@code NativePRNG} does on Linux when it reads
     * {@code /dev/urandom}.
     */
    private static final class BlockingRandom extends SecureRandom {

        private static final long serialVersionUID = 1L;

        @Override
        public int nextInt(int bound) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }
            return super.nextInt(bound);
        }
    }
}
