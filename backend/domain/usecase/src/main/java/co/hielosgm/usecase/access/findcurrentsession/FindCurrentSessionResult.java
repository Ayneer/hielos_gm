package co.hielosgm.usecase.access.findcurrentsession;

import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import java.time.Instant;
import java.util.List;

/**
 * FR-ACC-003: the working session of a request: its user, the functions the user reaches and when it
 * stops working.
 *
 * @param user the user of the session
 * @param roles the active roles of the user, which tell the functions and sites the user reaches
 * @param expiresAt when the session stops working
 */
public record FindCurrentSessionResult(User user, List<RoleAssignmentValue> roles, Instant expiresAt) {

    /**
     * Keeps an unmodifiable copy of the roles.
     */
    public FindCurrentSessionResult {
        roles = List.copyOf(roles);
    }
}
