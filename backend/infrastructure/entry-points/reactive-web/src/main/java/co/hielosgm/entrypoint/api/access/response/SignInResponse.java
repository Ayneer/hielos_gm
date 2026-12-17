package co.hielosgm.entrypoint.api.access.response;

import co.hielosgm.model.access.value.RoleAssignmentValue;
import co.hielosgm.model.shared.value.BusinessTimeValue;
import co.hielosgm.usecase.access.signin.SignInResult;
import java.util.List;
import java.util.UUID;

/**
 * FR-ACC-001: body of a successful sign-in (OpenAPI {@code SignInResponse}): the user, the active roles
 * and the expiry of the session. The token never goes in the body, only in the HttpOnly cookie
 * (ADR-009).
 *
 * @param user the user who signed in
 * @param roles the active roles of the user
 * @param expiresAt when the session stops working, with the Bogota offset (OpenAPI {@code Instant})
 */
public record SignInResponse(UserData user, List<RoleData> roles, String expiresAt) {

    /**
     * Builds the body from the result of the sign-in, without the token or the password hash.
     */
    public static SignInResponse from(SignInResult result) {
        return new SignInResponse(
                new UserData(result.user().id(), result.user().name().value(), result.user().email().value()),
                result.roles().stream().map(RoleData::from).toList(),
                BusinessTimeValue.toApiString(result.expiresAt()));
    }

    /**
     * The user who signed in (OpenAPI {@code SignedInUser}).
     *
     * @param id the identifier of the user
     * @param name the name of the person
     * @param email the address of the user
     */
    public record UserData(UUID id, String name, String email) {
    }

    /**
     * An active role of the user (OpenAPI {@code RoleAssignment}).
     *
     * @param name the name of the role
     * @param scope {@code ORGANIZATION} or {@code SITE}
     * @param siteId the site of the role; {@code null} for a role of the whole organization
     */
    public record RoleData(String name, String scope, UUID siteId) {

        /**
         * The role as the API shows it; also used by {@link CurrentSessionResponse}.
         */
        static RoleData from(RoleAssignmentValue assignment) {
            return new RoleData(assignment.roleName(), assignment.scope().name(), assignment.siteId());
        }
    }
}
