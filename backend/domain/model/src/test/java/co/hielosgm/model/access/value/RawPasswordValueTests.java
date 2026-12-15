package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-SEC-001: a password typed by a user never shows its value when it is printed or logged.
 */
class RawPasswordValueTests {

    private static final String SECRET = "S3cret-Value!";

    record LoginAttempt(String email, RawPasswordValue password) {
    }

    @Test
    @DisplayName("NFR-SEC-001: the text of a password is masked and never contains its value")
    void textIsMasked() {
        RawPasswordValue password = RawPasswordValue.of(SECRET);

        assertThat(password).hasToString("***");
        assertThat(password.toString()).doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: an object that holds a password prints it masked")
    void holderPrintsItMasked() {
        LoginAttempt attempt = new LoginAttempt("admin@hielosgm.co", RawPasswordValue.of(SECRET));

        assertThat(attempt.toString())
                .isEqualTo("LoginAttempt[email=admin@hielosgm.co, password=***]")
                .doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: the value stays available to hash it, spaces included")
    void valueIsKept() {
        assertThat(RawPasswordValue.of(" " + SECRET + " ").value()).isEqualTo(" " + SECRET + " ");
    }

    @Test
    @DisplayName("NFR-SEC-001: a missing or empty password is rejected")
    void emptyIsRejected() {
        assertThatThrownBy(() -> RawPasswordValue.of(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RawPasswordValue.of("")).isInstanceOf(IllegalArgumentException.class);
    }
}
