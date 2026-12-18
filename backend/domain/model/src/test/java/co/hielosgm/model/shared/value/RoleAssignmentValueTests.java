package co.hielosgm.model.shared.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.shared.enums.RoleScope;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-001: the functions of a user who signs in are the active roles assigned to the user, for the
 * whole organization or for one site.
 */
class RoleAssignmentValueTests {

    private static final UUID SITE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");

    @Test
    @DisplayName("FR-ACC-001: a role of the whole organization has no site")
    void organizationRoleHasNoSite() {
        RoleAssignmentValue assignment = new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null);

        assertThat(assignment.roleName()).isEqualTo("ADMINISTRATOR");
        assertThat(assignment.scope()).isEqualTo(RoleScope.ORGANIZATION);
        assertThat(assignment.siteId()).isNull();
        assertThatThrownBy(() -> new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, SITE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-001: a role of a site names its site")
    void siteRoleHasSite() {
        assertThat(new RoleAssignmentValue("SELLER", RoleScope.SITE, SITE).siteId()).isEqualTo(SITE);
        assertThatThrownBy(() -> new RoleAssignmentValue("SELLER", RoleScope.SITE, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "FR-ACC-001: \"{0}\" is not the name of a role")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("FR-ACC-001: an assignment needs the name of its role and its scope")
    void rejectsIncompleteAssignment(String roleName) {
        assertThatThrownBy(() -> new RoleAssignmentValue(roleName, RoleScope.ORGANIZATION, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RoleAssignmentValue("ADMINISTRATOR", null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
