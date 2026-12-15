package co.hielosgm.model.shared.value;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * NFR-DATA-001: an exact amount of Colombian pesos (COP) with a fixed scale of 2 (cents).
 *
 * <p>Immutable value object of the model; it only depends on Java. The rounding policy matches the
 * {@code Money} schema of {@code docs/openapi/hielos-gm.yaml}:
 * <ul>
 *   <li>products and divisions round to the cent with {@link RoundingMode#HALF_UP};</li>
 *   <li>{@link #roundToPeso()} rounds to a whole peso with {@link RoundingMode#HALF_UP}, so a half
 *       moves away from zero (12333.50 becomes 12334.00 and -0.50 becomes -1.00). Deciding when an
 *       amount is rounded to the peso belongs to the charging flow (FR-COST-006);</li>
 *   <li>input with more than 2 decimal places is rejected, never rounded.</li>
 * </ul>
 * Negative amounts are allowed. Every invalid argument, including {@code null}, throws
 * {@link IllegalArgumentException}.
 *
 * @param amount the amount, always with scale 2
 */
public record MoneyValue(BigDecimal amount) implements Comparable<MoneyValue> {

    /** Number of decimal places of every amount. */
    public static final int SCALE = 2;

    /** Rounding mode of products, divisions and {@link #roundToPeso()}. */
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /** Text format of the API: optional minus sign, digits, a dot and exactly 2 decimals. */
    private static final Pattern API_FORMAT = Pattern.compile("-?\\d+\\.\\d{2}");

    private static final MoneyValue ZERO = new MoneyValue(BigDecimal.ZERO);

    /**
     * Keeps a decimal with at most 2 decimal places, always with scale 2; trailing zeros beyond the cents
     * are ignored.
     *
     * @throws IllegalArgumentException if the amount is missing or has more than 2 decimal places
     */
    public MoneyValue {
        requireArgument(amount, "amount");
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException("Money accepts at most " + SCALE + " decimal places, got "
                    + amount.toPlainString());
        }
        amount = amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    /**
     * Reads an amount in the API format, for example {@code "12500.00"} or {@code "-1500.50"}.
     */
    public static MoneyValue parse(String text) {
        requireArgument(text, "text");
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Money text must not be empty");
        }
        if (!API_FORMAT.matcher(text).matches()) {
            throw new IllegalArgumentException("Invalid money format \"" + text
                    + "\": expected digits, a dot and exactly 2 decimals, for example 12500.00");
        }
        return new MoneyValue(new BigDecimal(text));
    }

    /**
     * Converts a decimal with at most 2 decimal places; trailing zeros beyond the cents are ignored.
     */
    public static MoneyValue of(BigDecimal amount) {
        return new MoneyValue(amount);
    }

    /**
     * Returns 0.00.
     */
    public static MoneyValue zero() {
        return ZERO;
    }

    /**
     * Returns the exact sum.
     */
    public MoneyValue plus(MoneyValue other) {
        requireArgument(other, "other");
        return new MoneyValue(amount.add(other.amount));
    }

    /**
     * Returns the exact difference.
     */
    public MoneyValue minus(MoneyValue other) {
        requireArgument(other, "other");
        return new MoneyValue(amount.subtract(other.amount));
    }

    /**
     * Multiplies by a factor, for example a quantity, and rounds the result to the cent with HALF_UP.
     */
    public MoneyValue times(BigDecimal factor) {
        requireArgument(factor, "factor");
        return new MoneyValue(amount.multiply(factor).setScale(SCALE, ROUNDING));
    }

    /**
     * Divides by a non-zero divisor and rounds the result to the cent with HALF_UP.
     */
    public MoneyValue dividedBy(BigDecimal divisor) {
        requireArgument(divisor, "divisor");
        if (divisor.signum() == 0) {
            throw new IllegalArgumentException("Money cannot be divided by zero");
        }
        return new MoneyValue(amount.divide(divisor, SCALE, ROUNDING));
    }

    /**
     * Rounds to a whole peso with HALF_UP: 12333.49 becomes 12333.00 and 12333.50 becomes 12334.00.
     */
    public MoneyValue roundToPeso() {
        return new MoneyValue(amount.setScale(0, ROUNDING));
    }

    /**
     * Returns the API text, for example {@code "12500.00"}; zero is always {@code "0.00"}.
     */
    public String toApiString() {
        return amount.toPlainString();
    }

    @Override
    public String toString() {
        return toApiString();
    }

    @Override
    public int compareTo(MoneyValue other) {
        requireArgument(other, "other");
        return amount.compareTo(other.amount);
    }

    private static void requireArgument(Object value, String name) {
        if (value == null) {
            throw new IllegalArgumentException("Money " + name + " must not be null");
        }
    }
}
