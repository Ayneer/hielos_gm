package co.hielosgm.usecase.access.resetpassword;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-002: the command to use a password link never shows the token or the password in its text.
 */
class ResetPasswordCommandTests {

    @Test
    @DisplayName("FR-ACC-002: the text of the command masks the token and the password")
    void textIsMasked() {
        ResetPasswordCommand command = new ResetPasswordCommand("q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw",
                "Hielo#2026");

        assertThat(command.toString()).isEqualTo("ResetPasswordCommand[token=***, password=***]");
        assertThat(command.password()).isEqualTo("Hielo#2026");
    }
}
