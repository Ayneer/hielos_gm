package co.hielosgm.model.catalog.entity;

import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import java.util.UUID;

/**
 * FR-CAT-004: a measurement unit of the organization, such as "Kilogramo (kg)" (MeasurementUnit of
 * MODELO-LOGICO). Storage locations, products and inputs use one; two units are compatible only if they
 * are the same, because the MVP does not convert between units.
 *
 * @param id the identifier that the database gave it; {@code null} while it is not saved
 * @param organizationId the organization that configured it
 * @param name the name of the unit, unique in the organization
 * @param symbol the symbol of the unit, unique in the organization
 * @param status the state of the unit
 * @param version the version for the optimistic lock (ADR-001, section 4)
 */
public record MeasurementUnit(UUID id, UUID organizationId, MeasurementUnitNameValue name,
        MeasurementUnitSymbolValue symbol, MeasurementUnitStatus status, long version) {

    /**
     * Rejects an incomplete unit or a negative version.
     */
    public MeasurementUnit {
        if (organizationId == null || name == null || symbol == null || status == null) {
            throw new IllegalArgumentException("The organization, the name, the symbol and the state are required");
        }
        if (version < 0) {
            throw new IllegalArgumentException("The version of a measurement unit is never negative");
        }
    }

    /**
     * Returns a new active unit of the organization, not saved yet.
     */
    public static MeasurementUnit create(UUID organizationId, MeasurementUnitNameValue name,
            MeasurementUnitSymbolValue symbol) {
        return new MeasurementUnit(null, organizationId, name, symbol, MeasurementUnitStatus.ACTIVE, 0);
    }

    /**
     * Returns this unit with another name, symbol and state and the version that the editor read, which
     * the repository checks when saving.
     */
    public MeasurementUnit change(MeasurementUnitNameValue newName, MeasurementUnitSymbolValue newSymbol,
            MeasurementUnitStatus newStatus, long readVersion) {
        return new MeasurementUnit(id, organizationId, newName, newSymbol, newStatus, readVersion);
    }

    /**
     * Tells whether the unit already has this name, symbol and state, so an edit would change nothing.
     */
    public boolean sameData(MeasurementUnitNameValue otherName, MeasurementUnitSymbolValue otherSymbol,
            MeasurementUnitStatus otherStatus) {
        return name.equals(otherName) && symbol.equals(otherSymbol) && status == otherStatus;
    }

    /**
     * Tells whether the unit may be used in new records.
     */
    public boolean isActive() {
        return status == MeasurementUnitStatus.ACTIVE;
    }
}
