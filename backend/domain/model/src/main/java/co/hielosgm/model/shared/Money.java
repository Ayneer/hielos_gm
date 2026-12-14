package co.hielosgm.model.shared;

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
 */
public final class Money implements Comparable<Money> {

    /** Number of decimal places of every amount. */
    public static final int SCALE = 2;

    /** Rounding mode of products, divisions and {@link #roundToPeso()}. */
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /** Text format of the API: optional minus sign, digits, a dot and exactly 2 decimals. */
    private static final Pattern API_FORMAT = Pattern.compile("-?\\d+\\.\\d{2}");

    private static final Money ZERO = new Money(BigDecimal.ZERO.setScale(SCALE));

    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Reads an amount in the API format, for example {@code "12500.00"} or {@code "-1500.50"}.
     */
    public static Money parse(String text) {
        requireArgument(text, "text");
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Money text must not be empty");
        }
        if (!API_FORMAT.matcher(text).matches()) {
            throw new IllegalArgumentException("Invalid money format \"" + text
                    + "\": expected digits, a dot and exactly 2 decimals, for example 12500.00");
        }
        return new Money(new BigDecimal(text));
    }

    /**
     * Converts a decimal with at most 2 decimal places; trailing zeros beyond the cents are ignored.
     */
    public static Money of(BigDecimal amount) {
        requireArgument(amount, "amount");
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException("Money accepts at most " + SCALE + " decimal places, got "
                    + amount.toPlainString());
        }
        return new Money(amount.setScale(SCALE, RoundingMode.UNNECESSARY));
    }

    /**
     * Returns 0.00.
     */
    public static Money zero() {
        return ZERO;
    }

    /**
     * Returns the exact sum.
     */
    public Money plus(Money other) {
        requireArgument(other, "other");
        return new Money(amount.add(other.amount));
    }

    /**
     * Returns the exact difference.
     */
    public Money minus(Money other) {
        requireArgument(other, "other");
        return new Money(amount.subtract(other.amount));
    }

    /**
     * Multiplies by a factor, for example a quantity, and rounds the result to the cent with HALF_UP.
     */
    public Money times(BigDecimal factor) {
        requireArgument(factor, "factor");
        return new Money(amount.multiply(factor).setScale(SCALE, ROUNDING));
    }

    /**
     * Divides by a non-zero divisor and rounds the result to the cent with HALF_UP.
     */
    public Money dividedBy(BigDecimal divisor) {
        requireArgument(divisor, "divisor");
        if (divisor.signum() == 0) {
            throw new IllegalArgumentException("Money cannot be divided by zero");
        }
        return new Money(amount.divide(divisor, SCALE, ROUNDING));
    }

    /**
     * Rounds to a whole peso with HALF_UP: 12333.49 becomes 12333.00 and 12333.50 becomes 12334.00.
     */
    public Money roundToPeso() {
        return new Money(amount.setScale(0, ROUNDING).setScale(SCALE, RoundingMode.UNNECESSARY));
    }

    /**
     * Returns the amount with scale 2.
     */
    public BigDecimal amount() {
        return amount;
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
    public boolean equals(Object other) {
        return this == other || other instanceof Money money && amount.equals(money.amount);
    }

    @Override
    public int hashCode() {
        return amount.hashCode();
    }

    @Override
    public int compareTo(Money other) {
        requireArgument(other, "other");
        return amount.compareTo(other.amount);
    }

    private static void requireArgument(Object value, String name) {
        if (value == null) {
            throw new IllegalArgumentException("Money " + name + " must not be null");
        }
    }
}
