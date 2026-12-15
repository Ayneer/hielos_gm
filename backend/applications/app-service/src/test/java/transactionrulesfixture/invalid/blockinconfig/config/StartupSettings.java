package transactionrulesfixture.invalid.blockinconfig.config;

import reactor.core.publisher.Mono;

/**
 * Blocks in the configuration without being a startup task.
 */
public class StartupSettings {

    public Object value() {
        return Mono.just("value").block();
    }
}
