package idempotencyfixture;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * NFR-DATA-003: loads the sample module {@code sales} of the idempotency tests.
 *
 * <p>It lives outside {@code co.hielosgm}, so only the tests that import this configuration see it.
 * Flyway first applies the migrations of the application (with the real table of keys) and then the
 * sample table of {@code db/idempotencyfixture}, in its own schema and with its own history, so it
 * never mixes with the history of the other test contexts that share the database.
 */
@TestConfiguration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = IdempotencyFixtureConfiguration.class)
// Like UseCasesConfig of the application: the sample use cases carry no Spring stereotype.
@ComponentScan(basePackageClasses = IdempotencyFixtureConfiguration.class, useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "^.+UseCase$"))
public class IdempotencyFixtureConfiguration {

    /** Schema of the sample table, also used for its Flyway history. */
    public static final String SCHEMA = "sales_idempotency_fixture";

    @Bean
    FlywayMigrationStrategy applicationAndFixtureMigrations() {
        return flyway -> {
            flyway.migrate();
            Flyway.configure()
                    .dataSource(flyway.getConfiguration().getDataSource())
                    .locations("classpath:db/idempotencyfixture")
                    .schemas(SCHEMA)
                    .load()
                    .migrate();
        };
    }
}
