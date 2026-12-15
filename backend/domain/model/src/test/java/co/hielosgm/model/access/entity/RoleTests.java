package co.hielosgm.model.access.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.enums.RoleScope;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the installation creates the role ADMINISTRATOR for the whole organization.
 */
class RoleTests {

    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");

    @Test
    @DisplayName("FR-ACC-009: the administrator role is ADMINISTRATOR with the organization as scope")
    void administratorRole() {
        Role role = Role.administrator(ORGANIZATION);

        assertThat(role.id()).isNull();
        assertThat(role.organizationId()).isEqualTo(ORGANIZATION);
        assertThat(role.name()).isEqualTo("ADMINISTRATOR");
        assertThat(role.scope()).isEqualTo(RoleScope.ORGANIZATION);
    }

    @Test
    @DisplayName("FR-ACC-009: a role needs an organization, a name and a scope")
    void requiredFields() {
        assertThatThrownBy(() -> new Role(null, null, "ADMINISTRATOR", RoleScope.ORGANIZATION))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Role(null, ORGANIZATION, null, RoleScope.SITE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Role(null, ORGANIZATION, " ", RoleScope.SITE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Role(null, ORGANIZATION, "Seller", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
