package com.mello.nathalia.zerosum.ledger.domain.money;

import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MoneyTest {

    static Stream<Arguments> prorateScenarios() {
        return Stream.of(
                arguments("100.00", new int[] {3, 1, 1},   List.of("60.00", "20.00", "20.00")),
                arguments("100.00", new int[] {50, 25, 25}, List.of("50.00", "25.00", "25.00")),
                arguments("100.00", new int[] {1, 1, 1},   List.of("33.34", "33.33", "33.33")),
                arguments("100.00", new int[] {3, 0, 1},   List.of("75.00", "0.00", "25.00")),
                arguments("0.05",   new int[] {70, 30},    List.of("0.04", "0.01")),
                arguments("0.05",   new int[] {0, 1, 1},   List.of("0.00", "0.03", "0.02")),
                arguments("-100.00", new int[] {3, 1, 1},  List.of("-60.00", "-20.00", "-20.00")),
                arguments("-100.00", new int[] {1, 1, 1},  List.of("-33.34", "-33.33", "-33.33"))
        );
    }

    @Test
    void newMoneyAlwaysHasTwoDecimalPlaces() {
        var money = Money.of("10", CurrencyCode.BRL);
        assertThat(money.amount()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void rejectsAmountWithMoreThanTwoDecimalPlaces() {
        assertThatThrownBy(() -> Money.of("10.005", CurrencyCode.BRL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Amount has more than 2 decimal places: 10.005");
    }

    @Test
    void moneyWithoutAmountIsRejected() {
        assertThatThrownBy(() -> Money.of(null, CurrencyCode.BRL))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Amount is required");
    }

    @Test
    void moneyWithoutCurrencyIsRejected() {
        assertThatThrownBy(() -> Money.of("10", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Currency is required");
    }

    @Test
    void negativeAmountIsAcceptedWithTwoDecimalPlaces() {
        var money = Money.of("-50", CurrencyCode.BRL);
        assertThat(money.amount()).isEqualTo(new BigDecimal("-50.00"));
    }

    @Test
    void amountsWithDifferentScalesAreEqual() {
        var money10_0 = Money.of("10.0", CurrencyCode.BRL);
        var money10_00 = Money.of("10.00", CurrencyCode.BRL);
        assertThat(money10_0).isEqualTo(money10_00);
        assertThat(money10_0).hasSameHashCodeAs(money10_00);
    }

    @Test
    void moneyWithDifferentCurrenciesAreNotEqual() {
        var moneyBrl = Money.of("10", CurrencyCode.BRL);
        var moneyUsd = Money.of("10", CurrencyCode.USD);
        assertThat(moneyBrl).isNotEqualTo(moneyUsd);
    }

    @Test
    void addMoneyWithSameCurrency() {
        var money10 = Money.of("10", CurrencyCode.BRL);
        var money5_50 = Money.of("5.50", CurrencyCode.BRL);
        var result = money10.add(money5_50);
        assertThat(result.amount()).isEqualTo(new BigDecimal("15.50"));
        assertThat(result.currencyCode()).isEqualTo(CurrencyCode.BRL);
    }

    @Test
    void subtractMoneyWithSameCurrency() {
        var money10_0 = Money.of("10.0", CurrencyCode.BRL);
        var money15_00 = Money.of("15.00", CurrencyCode.BRL);
        var result = money10_0.subtract(money15_00);
        assertThat(result.amount()).isEqualTo(new BigDecimal("-5.00"));
        assertThat(result.currencyCode()).isEqualTo(CurrencyCode.BRL);
    }

    @Test
    void compareDifferentMoneyWithSameCurrencyReturnsTrue() {
        var money10_00 = Money.of("10.00", CurrencyCode.BRL);
        var money5_00 = Money.of("5.00", CurrencyCode.BRL);

        assertThat(money10_00.isGreaterThan(money5_00)).isTrue();
        assertThat(money5_00.isLessThan(money10_00)).isTrue();
    }

    @Test
    void compareDifferentMoneyWithSameCurrencyReturnsFalse() {
        var money10_00 = Money.of("10.00", CurrencyCode.BRL);
        var money5_00 = Money.of("5.00", CurrencyCode.BRL);

        assertThat(money5_00.isGreaterThan(money10_00)).isFalse();
        assertThat(money10_00.isLessThan(money5_00)).isFalse();
    }

    @Test
    void compareEqualMoneyWithSameCurrency() {
        var money10_00 = Money.of("10.00", CurrencyCode.BRL);
        var money10_00_2 = Money.of("10.00", CurrencyCode.BRL);
        assertThat(money10_00.isGreaterThan(money10_00_2)).isFalse();
        assertThat(money10_00.isLessThan(money10_00_2)).isFalse();
    }

    @Test
    void verifyPositiveAmount() {
        var positiveMoney = Money.of("10.00", CurrencyCode.BRL);
        assertThat(positiveMoney.isPositive()).isTrue();
        var negativeMoney = Money.of("-10.00", CurrencyCode.BRL);
        assertThat(negativeMoney.isPositive()).isFalse();
    }

    @Test
    void verifyNegativeAmount() {
        var negativeMoney = Money.of("-10.00", CurrencyCode.BRL);
        assertThat(negativeMoney.isNegative()).isTrue();
        var positiveMoney = Money.of("10.00", CurrencyCode.BRL);
        assertThat(positiveMoney.isNegative()).isFalse();
    }

    @Test
    void verifyZeroAmount() {
        var zeroMoney = Money.of("0.00", CurrencyCode.BRL);
        assertThat(zeroMoney.isZero()).isTrue();
        assertThat(zeroMoney.isPositive()).isFalse();
        assertThat(zeroMoney.isNegative()).isFalse();
    }

    @Test
    void rejectOperationWhenOtherMoneyIsNull() {
        var money10 = Money.of("10", CurrencyCode.BRL);
        assertThatThrownBy(() -> money10.add(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Other money is required");

        assertThatThrownBy(() -> money10.subtract(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Other money is required");
    }

    @Test
    void rejectOperationWithDifferentCurrencies() {
        var moneyBRL = Money.of("10.00", CurrencyCode.BRL);
        var moneyUSD = Money.of("10.00", CurrencyCode.USD);

        assertThatThrownBy(() -> moneyBRL.add(moneyUSD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch:");

        assertThatThrownBy(() -> moneyBRL.subtract(moneyUSD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch:");
    }

    @Test
    void rejectComparisonWithDifferentCurrencies() {
        var moneyBRL = Money.of("10.00", CurrencyCode.BRL);
        var moneyUSD = Money.of("10.00", CurrencyCode.USD);

        assertThatThrownBy(() -> moneyBRL.isGreaterThan(moneyUSD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch:");

        assertThatThrownBy(() -> moneyBRL.isLessThan(moneyUSD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch:");
    }

    @Test
    void operatingOnMoneyAlwaysReturnsNewInstance() {
        var money1 = Money.of("10.00", CurrencyCode.BRL);
        var money2 = Money.of("10.00", CurrencyCode.BRL);
        var money3 = money1.add(money2);

        assertThat(money3).isNotSameAs(money1);
        assertThat(money3).isNotSameAs(money2);
        assertThat(money3).isNotEqualTo(money1);
        assertThat(money3).isNotEqualTo(money2);
        assertThat(money1.amount()).isEqualTo(new BigDecimal("10.00"));
        assertThat(money2.amount()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void splitPositive100CorrectlyInto3Parts() {
        var money = Money.of("100.00", CurrencyCode.BRL);
        var parts = money.split(3);

        assertThat(parts).containsExactly(
                Money.of("33.34", CurrencyCode.BRL),
                Money.of("33.33", CurrencyCode.BRL),
                Money.of("33.33", CurrencyCode.BRL)
        );
    }

    @Test
    void splitNegative100CorrectlyInto3Parts() {
        var money = Money.of("-100.00", CurrencyCode.BRL);
        var parts = money.split(3);

        assertThat(parts).containsExactly(
                Money.of("-33.34", CurrencyCode.BRL),
                Money.of("-33.33", CurrencyCode.BRL),
                Money.of("-33.33", CurrencyCode.BRL)
        );
    }

    @Test
    void splitZeroCorrectlyInto3Parts() {
        var money = Money.of("0", CurrencyCode.BRL);
        var parts = money.split(3);

        assertThat(parts).containsExactly(
                Money.of("0.00", CurrencyCode.BRL),
                Money.of("0.00", CurrencyCode.BRL),
                Money.of("0.00", CurrencyCode.BRL)
        );
    }

    @Test
    void split100CorrectlyInto4Parts() {
        var money = Money.of("100.00", CurrencyCode.BRL);
        var parts = money.split(4);

        assertThat(parts).hasSize(4);
        assertThat(parts.get(0).amount()).isEqualTo(new BigDecimal("25.00"));
        assertThat(parts.get(1).amount()).isEqualTo(new BigDecimal("25.00"));
        assertThat(parts.get(2).amount()).isEqualTo(new BigDecimal("25.00"));
        assertThat(parts.get(3).amount()).isEqualTo(new BigDecimal("25.00"));
    }

    @Test
    void splitOneCentCorrectlyInto3Parts() {
        var money = Money.of("0.01", CurrencyCode.BRL);
        var parts = money.split(3);

        assertThat(parts).hasSize(3);
        assertThat(parts.get(0).amount()).isEqualTo(new BigDecimal("0.01"));
        assertThat(parts.get(1).amount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(parts.get(2).amount()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void rejectSplitForInvalidNumberOfParts() {
        var money = Money.of("100.00", CurrencyCode.BRL);
        assertThatThrownBy(() -> money.split(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Number of parts must be greater than zero");

        assertThatThrownBy(() -> money.split(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Number of parts must be greater than zero");
    }

    @Test
    void sumOfPartsIsEqualToOriginal() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        var sum = original.split(3).stream()
                .reduce(Money.of("0", CurrencyCode.BRL), Money::add);

        assertThat(sum).isEqualTo(original);
    }

    @Test
    void partsListIsImmutable() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        var parts = original.split(3);
        assertThatThrownBy(() -> parts.add(Money.of("1.00", CurrencyCode.BRL)))
                .isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() -> parts.removeFirst())
                .isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() -> parts.set(0, Money.of("50.00", CurrencyCode.BRL)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest(name = "{0} with ratios {1} -> {2}")
    @MethodSource("prorateScenarios")
    void prorateWithDifferentAmountsAndRatios(String amount, int[] ratios, List<String> expected) {
        var original = Money.of(amount, CurrencyCode.BRL);
        var parts = original.prorate(ratios);

        assertThat(parts).containsExactlyElementsOf(
                expected.stream()
                        .map(v -> Money.of(v, CurrencyCode.BRL))
                        .toList());

        assertThat(parts.stream()
                .reduce(Money.of("0.00", CurrencyCode.BRL), Money::add))
                .isEqualTo(original);
    }

    @Test
    void rejectProrateWithNullRatios() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        assertThatThrownBy(() -> original.prorate(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Ratios are required");
    }

    @Test
    void rejectProrateWithEmptyRatios() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        assertThatThrownBy(() -> original.prorate())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ratios must not be empty");
    }

    @Test
    void rejectProrateWithSumOfRatiosEqualToZero() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        assertThatThrownBy(() -> original.prorate(0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Sum of ratios must be greater than zero");
    }

    @Test
    void rejectProrateWithNegativeRatio() {
        var original = Money.of("100.00", CurrencyCode.BRL);
        assertThatThrownBy(() -> original.prorate(2, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ratio must not be negative");
    }

    @ParameterizedTest(name = "{1}% of {0} with {2} -> {3}")
    @CsvSource({
            "10.01, 10, UP, 1.01",
            "10.01, 10, DOWN, 1.00",
            "10.01, 10, HALF_UP, 1.00",
            "10.01, 10, HALF_EVEN, 1.00",
            "10.05, 10, DOWN,      1.00",
            "10.05, 10, HALF_UP,   1.01",
            "10.15, 10, HALF_EVEN, 1.02",
            "10.15, 10, UP, 1.02",
            "-10.01, 10, UP, -1.01",
            "-10.01, 10, CEILING, -1.00",
            "-10.01, 10, HALF_UP, -1.00",
            "-10.01, 10, HALF_EVEN, -1.00",
            "100.00, 2.5, HALF_EVEN, 2.50",
            "100.00, 100, HALF_EVEN, 100.00",
            "10.05,  0,   HALF_EVEN, 0.00",
    })
    void applyPercentageAccordingToRoundingMode(String amount, BigDecimal percentage, RoundingMode roundingMode, String expected) {
        var original = Money.of(amount, CurrencyCode.BRL);
        var result = original.applyPercentage(percentage, roundingMode);
        assertThat(result).isEqualTo(Money.of(expected, CurrencyCode.BRL));
    }

    @Test
    void applyPercentageWithoutPercentage() {
        var money = Money.of("10.05", CurrencyCode.BRL);

        assertThatThrownBy(() -> money.applyPercentage(null, RoundingMode.HALF_EVEN))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Percentage is required");
    }

    @Test
    void applyPercentageWithoutRoundingMode() {
        var money = Money.of("10.05", CurrencyCode.BRL);
        var percentage = BigDecimal.valueOf(10);

        assertThatThrownBy(() -> money.applyPercentage(percentage, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Rounding mode is required");
    }

}
