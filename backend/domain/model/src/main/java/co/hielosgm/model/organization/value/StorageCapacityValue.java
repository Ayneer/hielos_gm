package co.hielosgm.model.organization.value;

import co.hielosgm.model.organization.exception.StorageCapacityInvalidException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * FR-ORG-002: the capacity of a storage location in its unit (kg in Hielos G&M): greater than zero,
 * with up to {@value #SCALE} decimals and up to 999999999.999, the size of the column
 * {@code organization.storage_location.capacity}. Going over it is only warned (FR-INV-007), never
 * blocked.
 *
 * @param value the capacity, always with {@value #SCALE} decimals
 */
public record StorageCapacityValue(BigDecimal value) {

    /** Decimals that the capacity keeps. */
    public static final int SCALE = 3;

    /** Largest capacity that the column keeps. */
    private static final BigDecimal MAX = new BigDecimal("999999999.999");

    /** A plain decimal number, as the API sends it: digits with an optional point and decimals. */
    private static final Pattern DECIMAL = Pattern.compile("\\d+(\\.\\d+)?");

    /**
     * Rejects a missing, zero, negative, too precise or too large capacity, and keeps it with
     * {@value #SCALE} decimals.
     *
     * @throws StorageCapacityInvalidException if the capacity breaks a rule
     */
    public StorageCapacityValue {
        if (value == null || value.signum() <= 0 || value.compareTo(MAX) > 0
                || value.stripTrailingZeros().scale() > SCALE) {
            throw new StorageCapacityInvalidException();
        }
        value = value.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    /**
     * Reads the capacity as the API sends it, a decimal string such as {@code "204.5"}.
     *
     * @throws StorageCapacityInvalidException if the text is missing, is not a plain decimal number or
     *     breaks a rule
     */
    public static StorageCapacityValue parse(String text) {
        if (text == null || !DECIMAL.matcher(text).matches()) {
            throw new StorageCapacityInvalidException();
        }
        return new StorageCapacityValue(new BigDecimal(text));
    }
}
