package co.hielosgm.access.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-SEC-001: a password typed by a user never shows its value when it is printed or logged.
 */
class RawPasswordTests {

    private static final String SECRET = "S3cret-Value!";

    record LoginAttempt(String email, RawPassword password) {
    }

    @Test
    @DisplayName("NFR-SEC-001: the text of a password is masked and never contains its value")
    void textIsMasked() {
        RawPassword password = RawPassword.of(SECRET);

        assertThat(password).hasToString("***");
        assertThat(password.toString()).doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: an object that holds a password prints it masked")
    void holderPrintsItMasked() {
        LoginAttempt attempt = new LoginAttempt("admin@hielosgm.co", RawPassword.of(SECRET));

        assertThat(attempt.toString())
                .isEqualTo("LoginAttempt[email=admin@hielosgm.co, password=***]")
                .doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: the value stays available to hash it, spaces included")
    void valueIsKept() {
        assertThat(RawPassword.of(" " + SECRET + " ").value()).isEqualTo(" " + SECRET + " ");
    }

    @Test
    @DisplayName("NFR-SEC-001: a missing or empty password is rejected")
    void emptyIsRejected() {
        assertThatThrownBy(() -> RawPassword.of(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RawPassword.of("")).isInstanceOf(IllegalArgumentException.class);
    }
}
