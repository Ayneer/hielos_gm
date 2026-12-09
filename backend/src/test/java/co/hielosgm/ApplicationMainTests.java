package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringApplicationRunListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * NFR-TST-001: the entry point {@code main} is covered by starting the application through it.
 *
 * <p>A {@link SpringApplication} hook keeps the context that {@code main} starts, so that the test
 * can check it and close it. The database address is given as the variables {@code DB_URL},
 * {@code DB_USER} and {@code DB_PASSWORD}, the same ones production uses (NFR-DATA-002).
 */
class ApplicationMainTests {

    private final AtomicReference<ConfigurableApplicationContext> started = new AtomicReference<>();

    @AfterEach
    void closeApplication() {
        ConfigurableApplicationContext context = started.getAndSet(null);
        if (context != null) {
            context.close();
        }
    }

    @Test
    @DisplayName("NFR-TST-001, NFR-DATA-002: main starts the reactive application with the database variables")
    void mainStartsApplication() {
        SpringApplicationRunListener capture = new SpringApplicationRunListener() {
            @Override
            public void started(ConfigurableApplicationContext context, Duration timeTaken) {
                started.set(context);
            }
        };
        PostgreSQLContainer postgres = PostgresTestConfiguration.startedContainer();
        String address = "//" + postgres.getHost() + ":" + postgres.getFirstMappedPort() + "/"
                + postgres.getDatabaseName();

        SpringApplication.withHook(application -> capture,
                () -> HielosGmApplication.main(new String[] {"--server.port=0", "--DB_URL=" + address,
                    "--DB_USER=" + postgres.getUsername(), "--DB_PASSWORD=" + postgres.getPassword()}));

        assertThat(started.get()).isNotNull();
        assertThat(started.get().isRunning()).isTrue();
        assertThat(started.get().getBean(HielosGmApplication.class)).isNotNull();
        assertThat(started.get().getEnvironment().getProperty("spring.r2dbc.url"))
                .isEqualTo("r2dbc:postgresql:" + address);
        assertThat(started.get().getEnvironment().getProperty("spring.flyway.url"))
                .isEqualTo("jdbc:postgresql:" + address);
    }
}
