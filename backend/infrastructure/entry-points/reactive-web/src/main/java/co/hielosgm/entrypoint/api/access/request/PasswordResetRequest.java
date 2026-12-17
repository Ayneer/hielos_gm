package co.hielosgm.entrypoint.api.access.request;

/**
 * FR-ACC-002: body of the request to create or reset the password with a link (OpenAPI
 * {@code PasswordResetRequest}). Its text masks both fields.
 *
 * @param token the token of the link
 * @param password the new password, exactly as typed
 */
public record PasswordResetRequest(String token, String password) {

    private static final String MASK = "***";

    @Override
    public String toString() {
        return "PasswordResetRequest[token=" + MASK + ", password=" + MASK + "]";
    }
}
