package co.hielosgm;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.blockhound.BlockingOperationError;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

/**
 * NFR-BE-001: blocking calls inside reactive flows are detected.
 *
 * <p>BlockHound is installed for every test run by the {@code blockhound-junit-platform}
 * launcher listener, so any test of the project fails if it blocks a non-blocking thread.
 */
class BlockingCallDetectionTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @Test
    @DisplayName("NFR-BE-001: a blocking call on a non-blocking thread fails the flow")
    void blockingCallOnNonBlockingThreadIsRejected() {
        Mono<Long> blockingFlow = Mono.delay(Duration.ofMillis(1))
                .map(tick -> {
                    sleepOneMillisecond();
                    return tick;
                });

        StepVerifier.create(blockingFlow)
                .expectError(BlockingOperationError.class)
                .verify(TIMEOUT);
    }

    @Test
    @DisplayName("NFR-BE-001: a blocking call on the parallel scheduler is rejected")
    void blockingCallOnParallelSchedulerIsRejected() {
        Mono<Integer> blockingFlow = Mono.fromCallable(() -> {
                    sleepOneMillisecond();
                    return 1;
                })
                .subscribeOn(Schedulers.parallel());

        StepVerifier.create(blockingFlow)
                .expectError(BlockingOperationError.class)
                .verify(TIMEOUT);
    }

    @Test
    @DisplayName("NFR-BE-001: a non-blocking flow completes normally")
    void nonBlockingFlowCompletes() {
        Flux<Integer> flow = Flux.range(1, 3)
                .publishOn(Schedulers.parallel())
                .map(value -> value * 2);

        StepVerifier.create(flow)
                .expectNext(2, 4, 6)
                .verifyComplete();
    }

    @Test
    @DisplayName("NFR-BE-001: blocking work offloaded to boundedElastic is allowed")
    void blockingCallOffloadedToBoundedElasticIsAllowed() {
        Mono<Integer> offloadedFlow = Mono.fromCallable(() -> {
                    sleepOneMillisecond();
                    return 1;
                })
                .subscribeOn(Schedulers.boundedElastic());

        StepVerifier.create(offloadedFlow)
                .expectNext(1)
                .verifyComplete();
    }

    private static void sleepOneMillisecond() {
        try {
            Thread.sleep(1);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
