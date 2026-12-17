package co.hielosgm.usecase.access.findcurrentsession;

/**
 * FR-ACC-003: the token that came in the session cookie of a request.
 *
 * @param token the secret of the cookie, exactly as it arrived; {@code null} when there is no cookie. It
 *     prints as {@code ***}
 */
public record FindCurrentSessionQuery(String token) {

    private static final String MASK = "***";

    @Override
    public String toString() {
        return "FindCurrentSessionQuery[token=" + MASK + "]";
    }
}
