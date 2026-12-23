package com.quotecalc;

import com.quotecalc.pricing.PriceCalculator;
import com.quotecalc.pricing.PriceCalculator.Breakdown;
import com.quotecalc.pricing.PriceCalculator.QuantityRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceCalculatorTest {
    private static final List<QuantityRule> RULES = List.of(new QuantityRule(100, new BigDecimal("10")));
    private static final BigDecimal DEALER = new BigDecimal("5");

    private static Breakdown quote(String unitPrice, int quantity, BigDecimal customerPercent) {
        return PriceCalculator.calculate(new BigDecimal(unitPrice), quantity, RULES, customerPercent);
    }

    @Test
    void workedExample() {
        Breakdown price = quote("500", 120, DEALER);
        assertEquals(new BigDecimal("60000.00"), price.subtotal());
        assertEquals(new BigDecimal("54000.00"), price.afterQuantityDiscount());
        assertEquals(new BigDecimal("51300.00"), price.finalPrice());
    }

    @Test
    void quantityDiscountStartsAtExactly100Units() {
        assertEquals(new BigDecimal("49500.00"), quote("500", 99, BigDecimal.ZERO).finalPrice());
        assertEquals(new BigDecimal("45000.00"), quote("500", 100, BigDecimal.ZERO).finalPrice());
    }

    @Test
    void highestReachedTierWinsWhateverTheOrder() {
        List<QuantityRule> tiers = List.of(new QuantityRule(500, new BigDecimal("15")), RULES.get(0));
        assertEquals(new BigDecimal("4250.00"),
                PriceCalculator.calculate(BigDecimal.TEN, 500, tiers, BigDecimal.ZERO).finalPrice());
    }

    @Test
    void roundsHalfUpToPaise() {
        assertEquals(new BigDecimal("0.96"), quote("1.01", 1, DEALER).finalPrice());
        assertEquals(new BigDecimal("0.10"), quote("0.10", 1, DEALER).finalPrice());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> quote("500", 0, DEALER));
        assertThrows(IllegalArgumentException.class, () -> quote("500", 1_000_001, DEALER));
        assertThrows(IllegalArgumentException.class, () -> quote("0", 1, DEALER));
        assertThrows(IllegalArgumentException.class, () -> quote("500", 1, new BigDecimal("101")));
    }
}
