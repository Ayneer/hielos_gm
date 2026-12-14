package auditfixture;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * NFR-SEC-004: loads the sample module {@code finance} of the audit tests.
 *
 * <p>It lives outside {@code co.hielosgm}, so only the tests that import this configuration see it.
 * Flyway first applies the migrations of the application (with the real audit log) and then the
 * sample table of {@code db/auditfixture}, in its own schema and with its own history.
 */
@TestConfiguration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = AuditFixtureConfiguration.class)
// Like UseCasesConfig of the application: the sample use cases carry no Spring stereotype.
@ComponentScan(basePackageClasses = AuditFixtureConfiguration.class, useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "^.+UseCase$"))
public class AuditFixtureConfiguration {

    /** Schema of the sample table, also used for its Flyway history. */
    public static final String SCHEMA = "finance_audit_fixture";

    @Bean
    FlywayMigrationStrategy applicationAndFixtureMigrations() {
        return flyway -> {
            flyway.migrate();
            Flyway.configure()
                    .dataSource(flyway.getConfiguration().getDataSource())
                    .locations("classpath:db/auditfixture")
                    .schemas(SCHEMA)
                    .load()
                    .migrate();
        };
    }
}
