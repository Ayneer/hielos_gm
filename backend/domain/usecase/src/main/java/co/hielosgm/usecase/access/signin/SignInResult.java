package co.hielosgm.usecase.access.signin;

import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.model.access.value.SessionTokenValue;
import java.time.Instant;
import java.util.List;

/**
 * FR-ACC-001: the user who signed in, the functions the user reaches and the new session.
 *
 * @param user the user who signed in
 * @param roles the active roles of the user, which tell the functions and sites the user reaches
 * @param token the secret of the session, only to put it in the cookie; it prints as {@code ***}
 * @param expiresAt when the session stops working
 */
public record SignInResult(User user, List<RoleAssignmentValue> roles, SessionTokenValue token, Instant expiresAt) {

    /**
     * Keeps an unmodifiable copy of the roles.
     */
    public SignInResult {
        roles = List.copyOf(roles);
    }
}
