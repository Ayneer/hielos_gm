package co.hielosgm.usecase.organization.findstoragelocation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitUseCase;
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
 * FR-ORG-002: a storage location is found only from its own site; from another site it does not exist.
 * FR-CAT-004: it comes with its measurement unit. Tested with doubles of the tables, without database.
 */
class FindStorageLocationUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final FindStorageLocationUseCase useCase = new FindStorageLocationUseCase(locations,
            new FindSiteUseCase(sites), new FindMeasurementUnitUseCase(units));
    private MeasurementUnit kilogram;
    private Site north;
    private Site south;
    private StorageLocation northFreezer;

    @BeforeEach
    void addData() {
        north = sites.add(ORGANIZATION, "Sede norte", 0);
        south = sites.add(ORGANIZATION, "Sede sur", 0);
        kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);
        northFreezer = locations.create(StorageLocation.create(ORGANIZATION, north.id(),
                new StorageLocationNameValue("Congelador 1"), kilogram.id(),
                StorageCapacityValue.parse("204"))).block();
    }

    @Test
    @DisplayName("FR-ORG-002, FR-CAT-004: a storage location is found from its own site, with its unit")
    void foundFromItsSite() {
        StepVerifier.create(useCase.execute(new FindStorageLocationQuery(ADMINISTRATOR, north.id(),
                        northFreezer.id())))
                .expectNext(new FindStorageLocationResult(northFreezer, kilogram))
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location of another site is not found, as one that does not exist")
    void notFoundFromOtherSite() {
        StepVerifier.create(useCase.execute(new FindStorageLocationQuery(ADMINISTRATOR, south.id(),
                        northFreezer.id())))
                .verifyError(StorageLocationNotFoundException.class);
        StepVerifier.create(useCase.execute(new FindStorageLocationQuery(ADMINISTRATOR, north.id(),
                        UUID.fromString("00000000-0000-0000-0000-0000000000ff"))))
                .verifyError(StorageLocationNotFoundException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: another role is denied, and a request without active site is rejected")
    void deniedOrWithoutSite() {
        StepVerifier.create(useCase.execute(new FindStorageLocationQuery(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id()), north.id(), northFreezer.id())))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new FindStorageLocationQuery(ADMINISTRATOR, null, northFreezer.id())))
                .verifyError(ActiveSiteRequiredException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: the query needs its requester and the storage location")
    void queryNeedsRequesterAndId() {
        assertThatThrownBy(() -> new FindStorageLocationQuery(null, north.id(), northFreezer.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FindStorageLocationQuery(ADMINISTRATOR, north.id(), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FindStorageLocationResult(null, kilogram))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FindStorageLocationResult(northFreezer, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
