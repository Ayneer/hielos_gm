package co.hielosgm.usecase.organization.countstoragelocationsbyunit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.InMemoryStorageLocations;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: counts the storage locations of every site of the organization that use a measurement
 * unit, so the catalog does not delete a unit in use.
 */
class CountStorageLocationsByUnitUseCaseTests {

    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c2");
    private static final UUID KILOGRAM = UUID.fromString("00000000-0000-0000-0000-f00000000001");
    private static final UUID POUND = UUID.fromString("00000000-0000-0000-0000-f00000000002");

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final CountStorageLocationsByUnitUseCase useCase = new CountStorageLocationsByUnitUseCase(locations);

    @Test
    @DisplayName("FR-CAT-004: the storage locations of every site of the organization that use the unit count")
    void countsEverySiteOfTheOrganization() {
        Site north = sites.add(ORGANIZATION, "Sede norte", 0);
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);
        Site foreign = sites.add(OTHER_ORGANIZATION, "Sede ajena", 0);
        add(ORGANIZATION, north, KILOGRAM);
        add(ORGANIZATION, south, KILOGRAM);
        add(OTHER_ORGANIZATION, foreign, POUND);

        StepVerifier.create(useCase.execute(new CountStorageLocationsByUnitQuery(ORGANIZATION, KILOGRAM)))
                .expectNext(2L)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new CountStorageLocationsByUnitQuery(ORGANIZATION, POUND)))
                .expectNext(0L)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-CAT-004: the query needs the organization and the unit")
    void queryNeedsOrganizationAndUnit() {
        assertThatThrownBy(() -> new CountStorageLocationsByUnitQuery(null, KILOGRAM))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CountStorageLocationsByUnitQuery(ORGANIZATION, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void add(UUID organizationId, Site site, UUID unitId) {
        locations.create(StorageLocation.create(organizationId, site.id(), new StorageLocationNameValue("Congelador"),
                unitId, StorageCapacityValue.parse("100"))).block();
    }
}
