package co.hielosgm.model.shared.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR-DATA-001: amounts in Colombian pesos are exact decimals with two decimal places, and the
 * rounding policy matches the Money schema of the OpenAPI contract.
 */
class MoneyValueTests {

    private static final Path OPENAPI = Path.of("..", "docs", "openapi", "hielos-gm.yaml");

    @Test
    @DisplayName("NFR-DATA-001: 0.10 plus 0.20 is exactly 0.30")
    void addsWithoutBinaryError() {
        assertThat(MoneyValue.parse("0.10").plus(MoneyValue.parse("0.20"))).isEqualTo(MoneyValue.parse("0.30"));
        assertThat(MoneyValue.parse("0.10").plus(MoneyValue.parse("0.20")).toApiString()).isEqualTo("0.30");
    }

    @Test
    @DisplayName("NFR-DATA-001: adding 0.10 a thousand times is exactly 100.00")
    void sumOfManyCentsIsExact() {
        MoneyValue total = Stream.generate(() -> MoneyValue.parse("0.10")).limit(1000)
                .reduce(MoneyValue.zero(), MoneyValue::plus);

        assertThat(total.toApiString()).isEqualTo("100.00");
    }

    @Test
    @DisplayName("NFR-DATA-001: subtraction is exact and may give a negative amount")
    void subtractsExactly() {
        assertThat(MoneyValue.parse("1.00").minus(MoneyValue.parse("0.90")).toApiString()).isEqualTo("0.10");
        assertThat(MoneyValue.parse("1000.00").minus(MoneyValue.parse("2500.50")).toApiString()).isEqualTo("-1500.50");
    }

    @Test
    @DisplayName("NFR-DATA-001: 37000.00 divided by 3 is 12333.33")
    void dividesToTheCent() {
        assertThat(MoneyValue.parse("37000.00").dividedBy(new BigDecimal("3")).toApiString()).isEqualTo("12333.33");
    }

    @ParameterizedTest(name = "NFR-DATA-001: {0} divided by {1} rounds half up to {2}")
    @CsvSource({
        "0.05,   2,    0.03",
        "0.01,   2,    0.01",
        "-0.05,  2,    -0.03",
        "20.00,  3,    6.67",
        "10.00,  4,    2.50",
        "100.00, 0.3,  333.33",
        "1.00,   -4,   -0.25"
    })
    void divisionRoundsHalfUpToTheCent(String amount, String divisor, String expected) {
        assertThat(MoneyValue.parse(amount).dividedBy(new BigDecimal(divisor)).toApiString()).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-DATA-001: 100.00 divided by 3 and multiplied by 3 has no binary error")
    void divideThenMultiplyHasNoBinaryError() {
        MoneyValue third = MoneyValue.parse("100.00").dividedBy(new BigDecimal("3"));

        assertThat(third.times(new BigDecimal("3")).toApiString()).isEqualTo("99.99");
    }

    @ParameterizedTest(name = "NFR-DATA-001: {0} times {1} rounds half up to {2}")
    @CsvSource({
        "2500.00, 3,     7500.00",
        "1999.99, 2.5,   4999.98",
        "0.15,    0.5,   0.08",
        "-0.15,   0.5,   -0.08",
        "12.34,   0,     0.00",
        "12.34,   -1,    -12.34"
    })
    void multiplicationRoundsHalfUpToTheCent(String amount, String factor, String expected) {
        assertThat(MoneyValue.parse(amount).times(new BigDecimal(factor)).toApiString()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "NFR-DATA-001: {0} rounds to the peso as {1}")
    @CsvSource({
        "12333.49,  12333.00",
        "12333.50,  12334.00",
        "12333.51,  12334.00",
        "12334.50,  12335.00",
        "12333.33,  12333.00",
        "12500.00,  12500.00",
        "0.49,      0.00",
        "0.50,      1.00",
        "-0.49,     0.00",
        "-0.50,     -1.00",
        "-12333.50, -12334.00",
        "-12333.49, -12333.00"
    })
    void roundsToThePesoHalfUp(String amount, String expected) {
        assertThat(MoneyValue.parse(amount).roundToPeso().toApiString()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "NFR-DATA-001: negative zero {0} is written as 0.00")
    @ValueSource(strings = {"-0.00", "-0.49"})
    void negativeZeroIsWrittenAsZero(String amount) {
        MoneyValue zero = MoneyValue.parse(amount).roundToPeso();

        assertThat(zero.toApiString()).isEqualTo("0.00");
        assertThat(zero.toString()).isEqualTo("0.00");
        assertThat(zero).isEqualTo(MoneyValue.zero());
    }

    @Test
    @DisplayName("NFR-DATA-001: a product that rounds to zero from a negative amount is 0.00")
    void negativeProductRoundingToZeroIsZero() {
        assertThat(MoneyValue.parse("-0.01").times(new BigDecimal("0.1")).toApiString()).isEqualTo("0.00");
    }

    @Test
    @DisplayName("NFR-DATA-001: amounts are always written with two decimals and no exponent")
    void writesTwoDecimalsWithoutExponent() {
        assertThat(MoneyValue.zero().toApiString()).isEqualTo("0.00");
        assertThat(MoneyValue.of(new BigDecimal("12500")).toApiString()).isEqualTo("12500.00");
        assertThat(MoneyValue.of(new BigDecimal("12.5")).toApiString()).isEqualTo("12.50");
        assertThat(MoneyValue.of(new BigDecimal("1E+7")).toApiString()).isEqualTo("10000000.00");
        assertThat(MoneyValue.of(new BigDecimal("12.500")).toApiString()).isEqualTo("12.50");
        assertThat(MoneyValue.of(new BigDecimal("12500.00")).amount()).isEqualByComparingTo("12500").hasScaleOf(2);
    }

    @Test
    @DisplayName("NFR-DATA-001: very large amounts stay exact")
    void largeAmountsStayExact() {
        MoneyValue large = MoneyValue.parse("999999999999999999999.99");

        assertThat(large.plus(MoneyValue.parse("0.01")).toApiString()).isEqualTo("1000000000000000000000.00");
        assertThat(large.dividedBy(new BigDecimal("3")).toApiString()).isEqualTo("333333333333333333333.33");
    }

    @Test
    @DisplayName("NFR-DATA-001: equal amounts are equal, have the same hash and compare as equal")
    void equalityAndOrder() {
        MoneyValue first = MoneyValue.parse("12500.00");
        MoneyValue same = MoneyValue.of(new BigDecimal("12500"));
        MoneyValue other = MoneyValue.parse("12500.01");

        assertThat(first).isEqualTo(same).hasSameHashCodeAs(same).isNotEqualTo(other);
        assertThat(first.equals(first)).isTrue();
        assertThat(first.equals(null)).isFalse();
        assertThat(first.equals("12500.00")).isFalse();
        assertThat(first.compareTo(same)).isZero();
        assertThat(first.compareTo(other)).isNegative();
        assertThat(other.compareTo(first)).isPositive();
        assertThat(MoneyValue.parse("-1.00").compareTo(MoneyValue.zero())).isNegative();
    }

    @ParameterizedTest(name = "NFR-DATA-001: the text [{0}] is rejected")
    @ValueSource(strings = {"12,5", "abc", "1e3", "", " 12.00", "12.00 ", "12.345", "12.5", "12", ".50",
        "+12.00", "12.", "1 000.00", "--1.00", "12.00.00", "１２.００"})
    void rejectsInvalidText(String text) {
        assertThatThrownBy(() -> MoneyValue.parse(text))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(text.isEmpty() ? "empty" : "format");
    }

    @ParameterizedTest(name = "NFR-DATA-001: a null text is rejected")
    @NullSource
    void rejectsNullText(String text) {
        assertThatThrownBy(() -> MoneyValue.parse(text))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null");
    }

    @Test
    @DisplayName("NFR-DATA-001: a decimal with more than two decimal places is rejected, not rounded")
    void rejectsMoreThanTwoDecimals() {
        assertThatThrownBy(() -> MoneyValue.of(new BigDecimal("12.345")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2 decimal places");
    }

    @Test
    @DisplayName("NFR-DATA-001: null arguments are rejected")
    void rejectsNullArguments() {
        MoneyValue money = MoneyValue.parse("1.00");

        assertThatThrownBy(() -> MoneyValue.of(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> money.plus(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> money.minus(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> money.times(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> money.dividedBy(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> money.compareTo(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "NFR-DATA-001: dividing by {0} is rejected")
    @ValueSource(strings = {"0", "0.00", "-0"})
    void rejectsDivisionByZero(String divisor) {
        assertThatThrownBy(() -> MoneyValue.parse("37000.00").dividedBy(new BigDecimal(divisor)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("zero");
    }

    @Test
    @DisplayName("NFR-DATA-001: the OpenAPI Money schema is a decimal string that accepts every MoneyValue output")
    void openApiPatternAcceptsMoneyOutput() throws IOException {
        Map<String, Object> schema = moneySchema();
        Pattern pattern = Pattern.compile((String) schema.get("pattern"));
        List<MoneyValue> samples = List.of(MoneyValue.zero(), MoneyValue.parse("12500.00"), MoneyValue.parse("37000.00")
                .dividedBy(new BigDecimal("3")), MoneyValue.parse("-1500.50"), MoneyValue.parse("-0.49").roundToPeso(),
                MoneyValue.parse("999999999999999999999.99"));

        assertThat(schema).containsEntry("type", "string");
        assertThat(samples).allSatisfy(money -> assertThat(pattern.matcher(money.toApiString()).matches())
                .as(money.toApiString()).isTrue());
        assertThat(List.of("12.5", "12", "12.345", "1e3", "12,50", "-0.0"))
                .allSatisfy(text -> assertThat(pattern.matcher(text).matches()).as(text).isFalse());
        assertThat((List<?>) schema.get("examples")).allSatisfy(example ->
                assertThat(MoneyValue.parse((String) example).toApiString()).isEqualTo(example));
    }

    @Test
    @DisplayName("NFR-DATA-001: the OpenAPI Money schema documents the HALF_UP rounding policy")
    void openApiDescribesRoundingPolicy() throws IOException {
        String description = (String) moneySchema().get("description");

        assertThat(description)
                .contains("HALF_UP")
                .contains("12333.50")
                .contains("12334.00")
                .contains("FR-COST-006");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> moneySchema() throws IOException {
        try (Reader reader = Files.newBufferedReader(OPENAPI, StandardCharsets.UTF_8)) {
            Map<String, Object> document = new Yaml().load(reader);
            Map<String, Object> components = (Map<String, Object>) document.get("components");
            Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
            return (Map<String, Object>) schemas.get("Money");
        }
    }
}
