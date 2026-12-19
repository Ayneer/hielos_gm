package co.hielosgm.entrypoint.api.access.response;

import co.hielosgm.entrypoint.api.access.response.SignInResponse.RoleData;
import co.hielosgm.entrypoint.api.access.response.SignInResponse.SiteData;
import co.hielosgm.entrypoint.api.access.response.SignInResponse.UserData;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.shared.value.BusinessTimeValue;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionResult;
import java.util.List;

/**
 * FR-ACC-003: body of the current session (OpenAPI {@code CurrentSessionResponse}): the same user, active
 * roles and expiry that the sign-in answered, so the frontend gets them back after reloading the page.
 * The token never goes in the body (ADR-009).
 *
 * @param user the user of the session
 * @param roles the active roles of the user
 * @param sites FR-ORG-002: the sites that the user sees, to choose the active site
 * @param expiresAt when the session stops working, with the Bogota offset (OpenAPI {@code Instant})
 */
public record CurrentSessionResponse(UserData user, List<RoleData> roles, List<SiteData> sites, String expiresAt) {

    /**
     * Builds the body from the session of the request and the sites that the user sees, without the
     * token or the password hash.
     */
    public static CurrentSessionResponse from(FindCurrentSessionResult session, List<Site> sites) {
        return new CurrentSessionResponse(
                new UserData(session.user().id(), session.user().name().value(), session.user().email().value()),
                session.roles().stream().map(RoleData::from).toList(),
                sites.stream().map(SiteData::from).toList(),
                BusinessTimeValue.toApiString(session.expiresAt()));
    }
}
