package co.hielosgm.usecase.access.signout;

/**
 * FR-ACC-003: the token of the session to close, as it came in the cookie.
 *
 * @param token the secret of the cookie, exactly as it arrived; {@code null} when there is no cookie. It
 *     prints as {@code ***}
 */
public record SignOutCommand(String token) {

    private static final String MASK = "***";

    @Override
    public String toString() {
        return "SignOutCommand[token=" + MASK + "]";
    }
}
