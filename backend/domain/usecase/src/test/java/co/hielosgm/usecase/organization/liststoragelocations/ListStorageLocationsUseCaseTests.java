package co.hielosgm.usecase.organization.liststoragelocations;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.enums.InventoryUnit;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.InMemoryStorageLocations;
import co.hielosgm.usecase.organization.RequesterFixtures;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ORG-002: the storage locations are read only in the active site; those of another site never
 * appear. Tested with doubles of the tables, without database.
 */
class ListStorageLocationsUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final ListStorageLocationsUseCase useCase =
            new ListStorageLocationsUseCase(locations, new FindSiteUseCase(sites));
    private Site north;
    private Site south;

    @BeforeEach
    void addSites() {
        north = sites.add(ORGANIZATION, "Sede norte", 0);
        south = sites.add(ORGANIZATION, "Sede sur", 0);
    }

    @Test
    @DisplayName("FR-ORG-002: each site lists only its own storage locations, ordered by name")
    void eachSiteListsItsOwn() {
        StorageLocation northFreezer2 = add(north, "Congelador 2");
        StorageLocation southFreezer = add(south, "Congelador sur");
        StorageLocation northFreezer1 = add(north, "congelador 1");

        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, north.id())))
                .expectNext(northFreezer1, northFreezer2)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, south.id())))
                .expectNext(southFreezer)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: a site without storage locations lists none, even if another site has them")
    void emptySiteListsNone() {
        add(north, "Congelador 1");

        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, south.id())))
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: another role is denied, and a missing or foreign active site is rejected")
    void deniedOrWrongSite() {
        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id()), north.id())))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, null)))
                .verifyError(ActiveSiteRequiredException.class);
        Site foreign = sites.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Sede ajena", 0);
        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, foreign.id())))
                .verifyError(SiteNotFoundException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: the query needs its requester")
    void queryNeedsRequester() {
        assertThatThrownBy(() -> new ListStorageLocationsQuery(null, north.id()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private StorageLocation add(Site site, String name) {
        return locations.create(StorageLocation.create(ORGANIZATION, site.id(), new StorageLocationNameValue(name),
                InventoryUnit.KG, StorageCapacityValue.parse("100"))).block();
    }
}
