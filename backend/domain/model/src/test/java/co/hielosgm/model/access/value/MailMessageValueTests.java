package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the email with the link has a recipient, a subject and a text.
 */
class MailMessageValueTests {

    private static final EmailAddressValue TO = new EmailAddressValue("admin@hielosgm.co");

    @Test
    @DisplayName("FR-ACC-009: an email keeps its recipient, subject and text")
    void keepsFields() {
        MailMessageValue message = new MailMessageValue(TO, "Asunto", "Texto");

        assertThat(message.to()).isEqualTo(TO);
        assertThat(message.subject()).isEqualTo("Asunto");
        assertThat(message.body()).isEqualTo("Texto");
    }

    @Test
    @DisplayName("FR-ACC-009: an email without recipient, subject or text is rejected")
    void rejectsIncompleteEmail() {
        assertThatThrownBy(() -> new MailMessageValue(null, "Asunto", "Texto"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailMessageValue(TO, null, "Texto")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailMessageValue(TO, " ", "Texto")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailMessageValue(TO, "Asunto", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailMessageValue(TO, "Asunto", "")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: the invitation to create the password greets the user and explains the link, in Spanish")
    void createPasswordInvitation() {
        String link = "https://app.hielosgm.co/auth/create-password?token=abc";

        MailMessageValue message =
                MailMessageValue.createPasswordInvitation(new PersonNameValue("Ana Gómez"), TO, link);

        assertThat(message.to()).isEqualTo(TO);
        assertThat(message.subject()).isEqualTo("Crea tu contraseña de Hielos G&M");
        assertThat(message.body()).startsWith("Hola, Ana Gómez.").contains(link).contains("30 minutos");
    }

    @Test
    @DisplayName("FR-ACC-002: the recovery email greets the user and explains the link, in Spanish")
    void createPasswordRecovery() {
        String link = "https://app.hielosgm.co/auth/reset-password?token=abc";

        MailMessageValue message =
                MailMessageValue.createPasswordRecovery(new PersonNameValue("Ana Gómez"), TO, link);

        assertThat(message.to()).isEqualTo(TO);
        assertThat(message.subject()).isEqualTo("Restablece tu contraseña de Hielos G&M");
        assertThat(message.body()).startsWith("Hola, Ana Gómez.").contains(link).contains("30 minutos")
                .contains("ignora este correo");
    }
}
