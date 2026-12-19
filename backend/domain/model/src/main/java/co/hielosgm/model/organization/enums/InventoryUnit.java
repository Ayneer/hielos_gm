package co.hielosgm.model.organization.enums;

import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import java.util.Arrays;

/**
 * FR-ORG-002: the unit in which a storage location measures its inventory and its capacity, chosen when
 * it is created. Hielos G&M measures in kg (SPEC); other units arrive with FR-ORG-001 if they are needed.
 */
public enum InventoryUnit {

    /** Kilograms. */
    KG;

    /**
     * Reads a unit by its exact code.
     *
     * @return the unit; {@code StorageUnitInvalidException} if the code is missing or not allowed
     */
    public static InventoryUnit parse(String code) {
        return Arrays.stream(values())
                .filter(unit -> unit.name().equals(code))
                .findFirst()
                .orElseThrow(StorageUnitInvalidException::new);
    }
}
