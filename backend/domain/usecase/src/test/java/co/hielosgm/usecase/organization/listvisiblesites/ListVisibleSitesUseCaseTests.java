package co.hielosgm.usecase.organization.listvisiblesites;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ORG-002: the sites that a user may choose as active site, for the session. Tested with a double of
 * the sites table, without database.
 */
class ListVisibleSitesUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c2");

    private final InMemorySites sites = new InMemorySites();
    private final ListVisibleSitesUseCase useCase = new ListVisibleSitesUseCase(sites);

    @Test
    @DisplayName("FR-ORG-002: the administrator sees every site of the organization, ordered by name")
    void administratorSeesEverySite() {
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);
        sites.add(OTHER_ORGANIZATION, "Sede ajena", 0);
        Site north = sites.add(ORGANIZATION, "Sede norte", 0);

        StepVerifier.create(useCase.execute(new ListVisibleSitesQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION))))
                .expectNext(north, south)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: a role of a site sees only its site, and a user without sites sees none")
    void siteRoleSeesItsSite() {
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);
        sites.add(ORGANIZATION, "Sede norte", 0);

        StepVerifier.create(useCase.execute(new ListVisibleSitesQuery(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, south.id()))))
                .expectNext(south)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new ListVisibleSitesQuery(
                        RequesterFixtures.seller(USER, ORGANIZATION))))
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: the query needs its requester")
    void queryNeedsRequester() {
        assertThatThrownBy(() -> new ListVisibleSitesQuery(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
