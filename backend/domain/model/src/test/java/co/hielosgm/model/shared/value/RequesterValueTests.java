package co.hielosgm.model.shared.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-003: who makes a request and which roles the session gives, so that each module decides which
 * role its use cases need without depending on the access module.
 */
class RequesterValueTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SITE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID OTHER_SITE = UUID.fromString("00000000-0000-0000-0000-0000000000d2");
    private static final RoleAssignmentValue ADMINISTRATOR =
            new RoleAssignmentValue(RoleAssignmentValue.ADMINISTRATOR, RoleScope.ORGANIZATION, null);
    private static final RoleAssignmentValue SELLER = new RoleAssignmentValue("SELLER", RoleScope.SITE, SITE);

    @Test
    @DisplayName("FR-ORG-003: a requester names its user, its organization and its roles")
    void namesUserOrganizationAndRoles() {
        RequesterValue requester = new RequesterValue(USER, ORGANIZATION, List.of(ADMINISTRATOR, SELLER));

        assertThat(requester.userId()).isEqualTo(USER);
        assertThat(requester.organizationId()).isEqualTo(ORGANIZATION);
        assertThat(requester.roles()).containsExactly(ADMINISTRATOR, SELLER);
        assertThatThrownBy(() -> new RequesterValue(null, ORGANIZATION, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RequesterValue(USER, null, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RequesterValue(USER, ORGANIZATION, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: the roles of a requester do not change after it is built")
    void keepsItsRoles() {
        List<RoleAssignmentValue> roles = new ArrayList<>(List.of(SELLER));
        RequesterValue requester = new RequesterValue(USER, ORGANIZATION, roles);

        roles.add(ADMINISTRATOR);

        assertThat(requester.roles()).containsExactly(SELLER);
        assertThatThrownBy(() -> requester.roles().add(ADMINISTRATOR))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: a role of the whole organization is told apart from the same role of a site")
    void tellsTheRolesOfTheOrganization() {
        RequesterValue requester = new RequesterValue(USER, ORGANIZATION, List.of(ADMINISTRATOR, SELLER));
        RequesterValue siteAdministrator = new RequesterValue(USER, ORGANIZATION,
                List.of(new RoleAssignmentValue(RoleAssignmentValue.ADMINISTRATOR, RoleScope.SITE, SITE)));

        assertThat(requester.hasOrganizationRole(RoleAssignmentValue.ADMINISTRATOR)).isTrue();
        assertThat(requester.hasOrganizationRole("SELLER")).isFalse();
        assertThat(requester.hasOrganizationRole("AUDITOR")).isFalse();
        assertThat(siteAdministrator.hasOrganizationRole(RoleAssignmentValue.ADMINISTRATOR)).isFalse();
        assertThat(new RequesterValue(USER, ORGANIZATION, List.of())
                .hasOrganizationRole(RoleAssignmentValue.ADMINISTRATOR)).isFalse();
    }

    @Test
    @DisplayName("FR-ORG-003: a requester with the role that the use case asks for goes on")
    void requesterWithTheRolePasses() {
        RequesterValue requester = new RequesterValue(USER, ORGANIZATION, List.of(ADMINISTRATOR));

        assertThat(requester.requireOrganizationRole(RoleAssignmentValue.ADMINISTRATOR)).isSameAs(requester);
    }

    @Test
    @DisplayName("FR-ORG-003: a requester without the role that the use case asks for is denied")
    void requesterWithoutTheRoleIsDenied() {
        RequesterValue seller = new RequesterValue(USER, ORGANIZATION, List.of(SELLER));

        assertThatThrownBy(() -> seller.requireOrganizationRole(RoleAssignmentValue.ADMINISTRATOR))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: a role of the whole organization sees every site, also the ones created later")
    void organizationRoleSeesEverySite() {
        RequesterValue administrator = new RequesterValue(USER, ORGANIZATION, List.of(ADMINISTRATOR));

        assertThat(administrator.canSee(SITE)).isTrue();
        assertThat(administrator.canSee(OTHER_SITE)).isTrue();
    }

    @Test
    @DisplayName("FR-ORG-002: a role of a site sees only that site, and no role sees nothing")
    void siteRoleSeesOnlyItsSite() {
        RequesterValue seller = new RequesterValue(USER, ORGANIZATION, List.of(SELLER));
        RequesterValue withoutRoles = new RequesterValue(USER, ORGANIZATION, List.of());

        assertThat(seller.canSee(SITE)).isTrue();
        assertThat(seller.canSee(OTHER_SITE)).isFalse();
        assertThat(seller.canSee(null)).isFalse();
        assertThat(withoutRoles.canSee(SITE)).isFalse();
    }
}
