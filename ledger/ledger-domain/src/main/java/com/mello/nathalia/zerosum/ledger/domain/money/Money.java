package com.mello.nathalia.zerosum.ledger.domain.money;

import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public record Money(BigDecimal amount, CurrencyCode currencyCode) {

    public Money {
        Objects.requireNonNull(amount, "Amount is required");
        Objects.requireNonNull(currencyCode, "Currency is required");
        try {
            amount = amount.setScale(2);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Amount has more than 2 decimal places: " + amount, e);
        }
    }

    public static Money of(String amount, CurrencyCode currencyCode) {
        Objects.requireNonNull(amount, "Amount is required");
        return new Money(new BigDecimal(amount), currencyCode);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currencyCode);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currencyCode);
    }

    public List<Money> split(int parts) {
        if (parts <= 0) {
            throw new IllegalArgumentException("Number of parts must be greater than zero");
        }

        int[] ratios = new int[parts];
        Arrays.fill(ratios, 1);
        return prorate(ratios);
    }

    public List<Money> prorate(int... ratios) {

        validateRatios(ratios);

        long cents = amount.unscaledValue().longValueExact();
        long sign = Long.signum(cents);
        long absolute = Math.abs(cents);
        long sumRatios = Arrays.stream(ratios).asLongStream().sum();

        long[] slices = new long[ratios.length];
        long distributed = 0;

        for (int i = 0; i < ratios.length; i++) {
            slices[i] = absolute * ratios[i] / sumRatios;
            distributed += slices[i];
        }

        long remainder = absolute - distributed;
        for (int i = 0; i < ratios.length && remainder > 0; i++) {
            if (ratios[i] > 0) {
                slices[i]++;
                remainder--;
            }
        }

        List<Money> result = new ArrayList<>();
        for (long slice : slices) {
            result.add(new Money(BigDecimal.valueOf(sign * slice, 2), currencyCode));
        }

        return List.copyOf(result);
    }

    public Money applyPercentage(BigDecimal percentage, RoundingMode roundingMode) {
        Objects.requireNonNull(percentage, "Percentage is required");
        Objects.requireNonNull(roundingMode, "Rounding mode is required");

        BigDecimal gross = amount.multiply(percentage).movePointLeft(2);
        return new Money(gross.setScale(2, roundingMode), currencyCode);
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) > 0;
    }

    public boolean isLessThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) < 0;
    }

    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isNegative() {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "Other money is required");
        if (currencyCode != other.currencyCode) {
            throw new IllegalArgumentException("Currency mismatch: " + currencyCode + " and " + other.currencyCode);
        }
    }

    private void validateRatios(int... ratios) {
        Objects.requireNonNull(ratios, "Ratios are required");

        if(ratios.length == 0) {
            throw new IllegalArgumentException("Ratios must not be empty");
        }

        if(Arrays.stream(ratios).anyMatch(peso -> peso < 0)) {
            throw new IllegalArgumentException("Ratio must not be negative");
        }

        if (Arrays.stream(ratios).asLongStream().sum() == 0) {
            throw new IllegalArgumentException("Sum of ratios must be greater than zero");
        }
    }
}