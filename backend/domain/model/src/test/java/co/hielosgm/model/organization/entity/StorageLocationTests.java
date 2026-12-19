package co.hielosgm.model.organization.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.enums.InventoryUnit;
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

    @Test
    @DisplayName("FR-ORG-002: a new storage location is of its site, in its unit, active, in version 0, without id")
    void newStorageLocation() {
        StorageLocation location = StorageLocation.create(ORGANIZATION, SITE, NAME, InventoryUnit.KG, CAPACITY);

        assertThat(location).isEqualTo(new StorageLocation(null, ORGANIZATION, SITE, NAME, InventoryUnit.KG,
                CAPACITY, StorageLocationStatus.ACTIVE, 0));
    }

    @Test
    @DisplayName("FR-ORG-002: an edited storage location keeps its site and takes the version that was read")
    void change() {
        StorageLocation location = new StorageLocation(ID, ORGANIZATION, SITE, NAME, InventoryUnit.KG, CAPACITY,
                StorageLocationStatus.ACTIVE, 4);
        StorageLocationNameValue newName = new StorageLocationNameValue("Congelador grande");
        StorageCapacityValue newCapacity = StorageCapacityValue.parse("250");

        assertThat(location.change(newName, newCapacity, 3)).isEqualTo(new StorageLocation(ID, ORGANIZATION, SITE,
                newName, InventoryUnit.KG, newCapacity, StorageLocationStatus.ACTIVE, 3));
        assertThat(location.sameData(NAME, StorageCapacityValue.parse("204.000"))).isTrue();
        assertThat(location.sameData(newName, CAPACITY)).isFalse();
        assertThat(location.sameData(NAME, newCapacity)).isFalse();
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location needs its organization, its site and the rest of its data")
    void rejectsIncomplete() {
        assertThatThrownBy(() -> new StorageLocation(ID, null, SITE, NAME, InventoryUnit.KG, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, null, NAME, InventoryUnit.KG, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, null, InventoryUnit.KG, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, null, CAPACITY,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, InventoryUnit.KG, null,
                StorageLocationStatus.ACTIVE, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, InventoryUnit.KG, CAPACITY,
                null, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StorageLocation(ID, ORGANIZATION, SITE, NAME, InventoryUnit.KG, CAPACITY,
                StorageLocationStatus.ACTIVE, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
