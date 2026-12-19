package co.hielosgm.model.organization.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.enums.StorageLocationStatus;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-002: a storage location always belongs to one site of the organization.
 */
class StorageLocationTests {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SITE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final StorageLocationNameValue NAME = new StorageLocationNameValue("Congelador 1");
    private static final StorageCapacityValue CAPACITY = StorageCapacityValue.parse("204");
    private static final UUID KILOGRAM = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
    private static final UUID POUND = UUID.fromString("00000000-0000-0000-0000-0000000000f2");

    @Test
    @DisplayName("FR-ORG-002: a new storage location is of its site, in its unit, active, in version 0, without id")
    void newStorageLocation() {
        StorageLocation location = StorageLocation.create(ORGANIZATION, SITE, NAME, KILOGRAM, CAPACITY);

        assertThat(location).isEqualTo(new StorageLocation(null, ORGANIZATION, SITE, NAME, KILOGRAM,
                CAPACITY, StorageLocationStatus.ACTIVE, 0));
    }

    @Test
    @DisplayName("FR-ORG-002, FR-CAT-004: an edited storage location keeps its site, may change its unit and takes"
            + " the read version")
    void change() {
        StorageLocation location = new StorageLocation(ID, ORGANIZATION, SITE, NAME, KILOGRAM, CAPACITY,
                StorageLocationStatus.ACTIVE, 4);
        StorageLocationNameValue newName = new StorageLocationNameValue("Congelador grande");
        StorageCapacityValue newCapacity = StorageCapacityValue.parse("250");

        assertThat(location.change(newName, POUND, newCapacity, 3)).isEqualTo(new StorageLocation(ID, ORGANIZATION,
                SITE, newName, POUND, newCapacity, StorageLocationStatus.ACTIVE, 3));
        assertThat(location.sameData(NAME, KILOGRAM, StorageCapacityValue.parse("204.000"))).isTrue();
        assertThat(location.sameData(newName, KILOGRAM, CAPACITY)).isFalse();
        assertThat(location.sameData(NAME, POUND, CAPACITY)).isFalse();
        assertThat(location.sameData(NAME, KILOGRAM, newCapacity)).isFalse();
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location needs its organization, its site and the rest of its data")
    void rejectsIncomplete() {
        assertThatThrownBy(() -> new StorageLocation(ID, null, SITE, NAME, KILOGRAM, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, null, NAME, KILOGRAM, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, null, KILOGRAM, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, null, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, KILOGRAM, null,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, KILOGRAM, CAPACITY,
                null, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, KILOGRAM, CAPACITY,
                StorageLocationStatus.ACTIVE, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
