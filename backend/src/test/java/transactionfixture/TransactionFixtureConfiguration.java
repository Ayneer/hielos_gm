package transactionfixture;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * NFR-DATA-002: loads the sample modules {@code sales} and {@code finance} of the transaction tests.
 *
 * <p>They live outside {@code co.hielosgm}, so only the tests that import this configuration see
 * them. Their tables exist only in the test migrations under {@code db/transactionfixture}.
 */
@TestConfiguration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = TransactionFixtureConfiguration.class)
public class TransactionFixtureConfiguration {
}
