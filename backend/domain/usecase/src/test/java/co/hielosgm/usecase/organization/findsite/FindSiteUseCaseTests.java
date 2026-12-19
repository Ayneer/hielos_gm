package co.hielosgm.usecase.organization.findsite;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ORG-002: the active site of a request must exist, be of the organization of the requester and be
 * one that the requester sees. Tested with a double of the sites table, without database.
 */
class FindSiteUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c2");

    private final InMemorySites sites = new InMemorySites();
    private final FindSiteUseCase useCase = new FindSiteUseCase(sites);

    @Test
    @DisplayName("FR-ORG-002: the administrator works in any site of the organization")
    void administratorWorksInAnySite() {
        Site north = sites.add(ORGANIZATION, "Sede norte", 0);
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);

        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION), north.id())))
                .expectNext(north)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION), south.id())))
                .expectNext(south)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: a role of a site works only in that site; another site is not found")
    void siteRoleWorksOnlyInItsSite() {
        Site north = sites.add(ORGANIZATION, "Sede norte", 0);
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);

        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id()), north.id())))
                .expectNext(north)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id()), south.id())))
                .verifyError(SiteNotFoundException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: a site of another organization or that does not exist is not found")
    void foreignOrMissingSiteIsNotFound() {
        Site foreign = sites.add(OTHER_ORGANIZATION, "Sede ajena", 0);

        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION), foreign.id())))
                .verifyError(SiteNotFoundException.class);
        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION),
                        UUID.fromString("00000000-0000-0000-0000-0000000000ff"))))
                .verifyError(SiteNotFoundException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: a request without active site is rejected before looking for it")
    void missingSiteIsRequired() {
        StepVerifier.create(useCase.execute(new FindSiteQuery(
                        RequesterFixtures.administrator(USER, ORGANIZATION), null)))
                .verifyError(ActiveSiteRequiredException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: the query needs its requester")
    void queryNeedsRequester() {
        assertThatThrownBy(() -> new FindSiteQuery(null, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
