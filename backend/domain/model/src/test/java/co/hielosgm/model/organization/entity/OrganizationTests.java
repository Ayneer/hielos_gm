package co.hielosgm.model.organization.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the installation creates the organization without a name; the profile comes later.
 */
class OrganizationTests {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000c1");

    @Test
    @DisplayName("FR-ACC-009: an organization may have no name until its profile is completed")
    void nameIsOptional() {
        assertThat(new Organization(ID, null).name()).isNull();
        assertThat(new Organization(ID, "Hielos G&M").name()).isEqualTo("Hielos G&M");
    }

    @Test
    @DisplayName("FR-ACC-009: an organization needs an id, and a given name needs text")
    void rejectsInvalidOrganization() {
        assertThatThrownBy(() -> new Organization(null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Organization(ID, " ")).isInstanceOf(IllegalArgumentException.class);
    }
}
