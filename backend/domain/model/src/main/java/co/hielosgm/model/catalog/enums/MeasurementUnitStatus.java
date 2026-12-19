package co.hielosgm.model.catalog.enums;

/**
 * FR-CAT-004: the state of a measurement unit.
 */
public enum MeasurementUnitStatus {

    /** The unit is offered for new records. */
    ACTIVE,

    /** The unit is not offered for new records; the records that already use it keep it. */
    INACTIVE
}
