package co.hielosgm;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * NFR-DATA-002: the real PostgreSQL that every Spring test connects to (ADR-001, section 4).
 *
 * <p>One container is started for the whole test run and shared by every application context.
 * {@code @ServiceConnection} gives its address to R2DBC and to Flyway, so no test writes database
 * properties by hand.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    /** Same major version as {@code compose.yaml}. */
    static final DockerImageName IMAGE = DockerImageName.parse("postgres:18-alpine");

    private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer(IMAGE);

    /**
     * Returns the shared container, starting it on first use.
     */
    static synchronized PostgreSQLContainer startedContainer() {
        if (!CONTAINER.isRunning()) {
            CONTAINER.start();
        }
        return CONTAINER;
    }

    /**
     * Shares the container with the application context. An empty destroy method keeps it running
     * when a context closes, because other contexts still use it; Testcontainers removes it when the
     * test run ends.
     */
    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return startedContainer();
    }
}
