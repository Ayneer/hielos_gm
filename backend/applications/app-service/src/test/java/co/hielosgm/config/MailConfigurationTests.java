package co.hielosgm.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.drivenadapter.log.access.LogMailSenderAdapter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009: the mode of the environment chooses how emails go out; a mode without implementation
 * stops the start, so a link is never lost without notice.
 */
class MailConfigurationTests {

    private final MailConfiguration configuration = new MailConfiguration();

    @Test
    @DisplayName("FR-ACC-009: the mode log writes the emails to the log instead of sending them")
    void logModeWritesToTheLog() {
        assertThat(configuration.mailSender("log")).isInstanceOf(LogMailSenderAdapter.class);
        assertThat(configuration.mailSender(" LOG ")).isInstanceOf(LogMailSenderAdapter.class);
    }

    @Test
    @DisplayName("FR-ACC-009: the mode smtp of pdn stops the start while no mail service is implemented")
    void smtpModeIsNotImplementedYet() {
        assertThatThrownBy(() -> configuration.mailSender("smtp"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("smtp")
                .hasMessageContaining("not implemented");
    }

    @ParameterizedTest(name = "FR-ACC-009: mode \"{0}\" stops the start")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "console", "mailpit"})
    @DisplayName("FR-ACC-009: a missing or unknown mail mode stops the start")
    void unknownModeStopsTheStart(String mode) {
        assertThatThrownBy(() -> configuration.mailSender(mode))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_MODE");
    }
}
