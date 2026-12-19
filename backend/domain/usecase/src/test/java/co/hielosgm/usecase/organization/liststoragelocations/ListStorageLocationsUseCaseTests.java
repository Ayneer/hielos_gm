package co.hielosgm.usecase.organization.liststoragelocations;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsUseCase;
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
 * appear. FR-CAT-004: each one comes with its measurement unit. Tested with doubles of the tables,
 * without database.
 */
class ListStorageLocationsUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final ListStorageLocationsUseCase useCase = new ListStorageLocationsUseCase(locations,
            new FindSiteUseCase(sites), new ListMeasurementUnitsUseCase(units));
    private Site north;
    private Site south;
    private MeasurementUnit kilogram;
    private MeasurementUnit pound;

    @BeforeEach
    void addSites() {
        north = sites.add(ORGANIZATION, "Sede norte", 0);
        south = sites.add(ORGANIZATION, "Sede sur", 0);
        kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);
        pound = units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.INACTIVE, 0);
    }

    @Test
    @DisplayName("FR-ORG-002, FR-CAT-004: each site lists only its own storage locations, ordered by name, each"
            + " with its unit, even a disabled one")
    void eachSiteListsItsOwn() {
        StorageLocation northFreezer2 = add(north, "Congelador 2", pound);
        StorageLocation southFreezer = add(south, "Congelador sur", kilogram);
        StorageLocation northFreezer1 = add(north, "congelador 1", kilogram);

        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, north.id())))
                .expectNext(new ListStorageLocationsResult(northFreezer1, kilogram),
                        new ListStorageLocationsResult(northFreezer2, pound))
                .verifyComplete();
        StepVerifier.create(useCase.execute(new ListStorageLocationsQuery(ADMINISTRATOR, south.id())))
                .expectNext(new ListStorageLocationsResult(southFreezer, kilogram))
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: a site without storage locations lists none, even if another site has them")
    void emptySiteListsNone() {
        add(north, "Congelador 1", kilogram);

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
    @DisplayName("FR-ORG-002, FR-CAT-004: the query needs its requester, and a result its storage location and unit")
    void queryNeedsRequester() {
        StorageLocation freezer = add(north, "Congelador 1", kilogram);

        assertThatThrownBy(() -> new ListStorageLocationsQuery(null, north.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ListStorageLocationsResult(null, kilogram))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ListStorageLocationsResult(freezer, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private StorageLocation add(Site site, String name, MeasurementUnit unit) {
        return locations.create(StorageLocation.create(ORGANIZATION, site.id(), new StorageLocationNameValue(name),
                unit.id(), StorageCapacityValue.parse("100"))).block();
    }
}
