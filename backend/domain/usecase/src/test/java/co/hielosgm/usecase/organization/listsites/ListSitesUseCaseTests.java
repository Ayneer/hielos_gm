package co.hielosgm.usecase.organization.listsites;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ORG-003: only the administrator reads the sites of the organization, ordered by name. Tested with
 * a double of the sites table, without database.
 */
class ListSitesUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c2");

    private final InMemorySites sites = new InMemorySites();
    private final ListSitesUseCase useCase = new ListSitesUseCase(sites);

    @Test
    @DisplayName("FR-ORG-003: the administrator reads only the sites of the organization, ordered by name")
    void administratorReadsSites() {
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);
        sites.add(OTHER_ORGANIZATION, "Sede ajena", 0);
        Site north = sites.add(ORGANIZATION, "Sede norte", 2);

        StepVerifier.create(useCase.execute(new ListSitesQuery(RequesterFixtures.administrator(USER, ORGANIZATION))))
                .expectNext(north, south)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-003: any other role is denied the sites")
    void otherRoleIsDenied() {
        sites.add(ORGANIZATION, "Sede norte", 0);

        StepVerifier.create(useCase.execute(new ListSitesQuery(RequesterFixtures.seller(USER, ORGANIZATION))))
                .verifyError(AccessDeniedException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: the query needs its requester")
    void queryNeedsRequester() {
        assertThatThrownBy(() -> new ListSitesQuery(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
