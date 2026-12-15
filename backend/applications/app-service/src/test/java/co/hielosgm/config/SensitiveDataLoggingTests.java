package co.hielosgm.config;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.value.RawPasswordValue;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.logging.LoggingInitializationContext;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.env.MockEnvironment;

/**
 * NFR-SEC-001: with the logging configuration of the application (logback-spring.xml, loaded by
 * Spring Boot as on startup), no password is readable in the console log.
 */
@ExtendWith(OutputCaptureExtension.class)
class SensitiveDataLoggingTests {

    private static final String SECRET = "S3cret-Value!";
    private static final Logger LOG = LoggerFactory.getLogger(SensitiveDataLoggingTests.class);

    private static LoggingSystem loggingSystem;

    record LoginRequest(String email, String password) {
    }

    record LoginCommand(String email, RawPasswordValue password) {
    }

    @BeforeAll
    static void loadApplicationLoggingConfiguration() {
        loggingSystem = LoggingSystem.get(SensitiveDataLoggingTests.class.getClassLoader());
        loggingSystem.beforeInitialize();
        loggingSystem.initialize(new LoggingInitializationContext(new MockEnvironment()), null, null);
    }

    @AfterAll
    static void releaseLoggingSystem() {
        loggingSystem.cleanUp();
    }

    @Test
    @DisplayName("NFR-SEC-001: a request printed by mistake in the log shows its password masked")
    void requestInLogIsMasked(CapturedOutput output) {
        LOG.info("Login received: {}", new LoginRequest("admin@hielosgm.co", SECRET));

        assertThat(output.getOut())
                .contains("Login received: LoginRequest[email=admin@hielosgm.co, password=***]")
                .doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: a JSON body with a password is masked in the log")
    void jsonBodyInLogIsMasked(CapturedOutput output) {
        LOG.warn("Rejected body {}", "{\"email\":\"admin@hielosgm.co\",\"password\":\"" + SECRET + "\"}");

        assertThat(output.getOut())
                .contains("Rejected body {\"email\":\"admin@hielosgm.co\",\"password\":\"***\"}")
                .doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: a command with a RawPasswordValue never shows the password in the log")
    void rawPasswordInLogIsMasked(CapturedOutput output) {
        LOG.info("Command {} and value {}", new LoginCommand("admin@hielosgm.co", RawPasswordValue.of(SECRET)),
                RawPasswordValue.of(SECRET));

        assertThat(output.getOut())
                .contains("Command LoginCommand[email=admin@hielosgm.co, password=***] and value ***")
                .doesNotContain(SECRET);
    }
}
