package co.hielosgm.entrypoint.api.access.request;

/**
 * FR-ACC-002: body of the request for a new password link (OpenAPI {@code PasswordRecoveryRequest}).
 *
 * @param email the address with which the user signs in
 */
public record PasswordRecoveryRequest(String email) {
}
