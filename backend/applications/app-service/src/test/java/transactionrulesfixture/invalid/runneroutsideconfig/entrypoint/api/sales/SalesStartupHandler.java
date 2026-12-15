package transactionrulesfixture.invalid.runneroutsideconfig.entrypoint.api.sales;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import reactor.core.publisher.Mono;

/**
 * A startup task outside the configuration that blocks.
 */
public class SalesStartupHandler implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        Mono.just("sales").block();
    }
}
