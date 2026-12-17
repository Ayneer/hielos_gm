package idempotencyfixture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionResult;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionUseCase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * NFR-DATA-003: loads the sample module {@code sales} of the idempotency tests.
 *
 * <p>It lives outside {@code co.hielosgm}, so only the tests that import this configuration see it.
 * Flyway first applies the migrations of the application (with the real table of keys) and then the
 * sample table of {@code db/idempotencyfixture}, in its own schema and with its own history, so it
 * never mixes with the history of the other test contexts that share the database.
 *
 * <p>FR-ACC-003: every route of the API needs a session, and the sample routes stand for the routes of
 * a user who already signed in. Signing in is not what these tests prove, so the session filter gets a
 * double of {@link FindCurrentSessionUseCase} that always finds the session of a sample user; the real
 * session is tested by {@code SessionLifecycleTests}.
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
    @Primary
    FindCurrentSessionUseCase signedInSampleUser() {
        FindCurrentSessionUseCase signedIn = mock(FindCurrentSessionUseCase.class);
        User user = new User(UUID.fromString("00000000-0000-0000-0000-0000000000b1"),
                UUID.fromString("00000000-0000-0000-0000-000000000001"), new PersonNameValue("Ana Gómez"),
                new EmailAddressValue("ana@hielosgm.co"), "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA",
                UserStatus.ACTIVE, Instant.parse("2026-12-15T15:00:00Z"));
        when(signedIn.execute(any())).thenReturn(
                Mono.just(new FindCurrentSessionResult(user, List.of(), Instant.parse("2099-01-01T00:00:00Z"))));
        return signedIn;
    }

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
