package com.quotecalc.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Works out a price in two steps: the quantity discount first, then the
 * customer discount on what is left. Amounts are rounded to paise after each step.
 */
public final class PriceCalculator {
    public static final int MAX_QUANTITY = 1_000_000;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** A discount that applies from {@code minQuantity} units upwards. */
    public record QuantityRule(int minQuantity, BigDecimal percent) {}

    public record Breakdown(int quantity, BigDecimal unitPrice, BigDecimal subtotal,
                            BigDecimal quantityDiscountPercent, BigDecimal afterQuantityDiscount,
                            BigDecimal customerDiscountPercent, BigDecimal finalPrice) {}

    private PriceCalculator() {}

    public static Breakdown calculate(BigDecimal unitPrice, int quantity,
                                      List<QuantityRule> rules, BigDecimal customerPercent) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }
        if (unitPrice.signum() <= 0) {
            throw new IllegalArgumentException("Unit price must be positive");
        }
        BigDecimal quantityPercent = rules.stream()
                .filter(rule -> quantity >= rule.minQuantity())
                .max((a, b) -> Integer.compare(a.minQuantity(), b.minQuantity()))
                .map(QuantityRule::percent)
                .orElse(BigDecimal.ZERO);

        BigDecimal subtotal = money(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        BigDecimal afterQuantity = discount(subtotal, quantityPercent);
        BigDecimal finalPrice = discount(afterQuantity, customerPercent);
        return new Breakdown(quantity, money(unitPrice), subtotal, quantityPercent,
                afterQuantity, customerPercent, finalPrice);
    }

    private static BigDecimal discount(BigDecimal amount, BigDecimal percent) {
        if (percent.signum() < 0 || percent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("Discount must be between 0 and 100 percent");
        }
        return money(amount.multiply(HUNDRED.subtract(percent)).divide(HUNDRED));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
