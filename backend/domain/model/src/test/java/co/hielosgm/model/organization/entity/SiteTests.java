package co.hielosgm.model.organization.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.value.SiteNameValue;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-003: a site of the organization, with its name, its state and its version.
 */
class SiteTests {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final SiteNameValue NAME = new SiteNameValue("Sede principal");

    @Test
    @DisplayName("FR-ORG-003: a new site is active, in version 0 and without id until it is saved")
    void newSite() {
        Site site = Site.create(ORGANIZATION, NAME);

        assertThat(site.id()).isNull();
        assertThat(site.organizationId()).isEqualTo(ORGANIZATION);
        assertThat(site.name()).isEqualTo(NAME);
        assertThat(site.status()).isEqualTo(SiteStatus.ACTIVE);
        assertThat(site.version()).isZero();
    }

    @Test
    @DisplayName("FR-ORG-003: renaming keeps the identity and the state, with the version that the editor read")
    void rename() {
        Site site = new Site(ID, ORGANIZATION, NAME, SiteStatus.ACTIVE, 3);

        assertThat(site.rename(new SiteNameValue("Sede norte"), 2))
                .isEqualTo(new Site(ID, ORGANIZATION, new SiteNameValue("Sede norte"), SiteStatus.ACTIVE, 2));
    }

    @Test
    @DisplayName("FR-ORG-003: a site needs its organization, name and state, and a version that is not negative")
    void rejectsIncompleteSite() {
        assertThatThrownBy(() -> new Site(ID, null, NAME, SiteStatus.ACTIVE, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Site(ID, ORGANIZATION, null, SiteStatus.ACTIVE, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Site(ID, ORGANIZATION, NAME, null, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Site(ID, ORGANIZATION, NAME, SiteStatus.ACTIVE, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
