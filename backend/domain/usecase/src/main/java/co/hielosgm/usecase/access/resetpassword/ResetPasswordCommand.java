package co.hielosgm.usecase.access.resetpassword;

/**
 * FR-ACC-002: the link that a user opened and the password that the user typed on its page.
 *
 * @param token the token of the link, as it arrived; it is never stored or written to the log
 * @param password the new password, exactly as typed; it is never stored or written to the log
 */
public record ResetPasswordCommand(String token, String password) {

    private static final String MASK = "***";

    @Override
    public String toString() {
        return "ResetPasswordCommand[token=" + MASK + ", password=" + MASK + "]";
    }
}
