package co.hielosgm.entrypoint.api.access.request;

/**
 * FR-ACC-001: body of the request to sign in (OpenAPI {@code SignInRequest}). Its text masks the
 * password.
 *
 * @param email the address with which the user signs in
 * @param password the password, exactly as typed
 */
public record SignInRequest(String email, String password) {

    private static final String MASK = "***";

    @Override
    public String toString() {
        return "SignInRequest[email=" + email + ", password=" + MASK + "]";
    }
}
