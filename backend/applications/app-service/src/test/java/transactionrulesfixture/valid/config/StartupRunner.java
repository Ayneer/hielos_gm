package transactionrulesfixture.valid.config;

import java.time.Duration;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: a startup task of the configuration waits once for its flow, before the server takes
 * requests (ADR-006).
 */
public class StartupRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        Mono.just("provisioned").block(Duration.ofSeconds(1));
    }
}
