package co.hielosgm.model.access.value;

/**
 * FR-ACC-009: an email for a user, in plain text.
 *
 * @param to the address that receives it
 * @param subject the subject, in Spanish
 * @param body the text, in Spanish
 */
public record MailMessageValue(EmailAddressValue to, String subject, String body) {

    /** Subject of the invitation to create the password. */
    public static final String CREATE_PASSWORD_SUBJECT = "Crea tu contraseña de Hielos G&M";

    /**
     * Rejects an email without recipient, subject or text.
     */
    public MailMessageValue {
        if (to == null) {
            throw new IllegalArgumentException("An email needs a recipient");
        }
        if (subject == null || subject.isBlank() || body == null || body.isBlank()) {
            throw new IllegalArgumentException("An email needs a subject and a text");
        }
    }

    /**
     * Returns the email that invites a new user to create the password with the given link, which
     * serves once and expires in 30 minutes.
     */
    public static MailMessageValue createPasswordInvitation(PersonNameValue name, EmailAddressValue to,
            String link) {
        String body = "Hola, " + name.value() + ".\n\n"
                + "Se creó tu cuenta de administrador de Hielos G&M. Antes de usar la aplicación, crea tu"
                + " contraseña con este enlace:\n\n"
                + link + "\n\n"
                + "El enlace sirve una sola vez y vence en 30 minutos.\n";
        return new MailMessageValue(to, CREATE_PASSWORD_SUBJECT, body);
    }
}
