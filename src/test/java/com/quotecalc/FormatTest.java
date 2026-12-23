package com.quotecalc;

import com.quotecalc.web.Format;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatTest {
    @Test
    void groupsMoneyTheIndianWay() {
        assertEquals("₹0.00", Format.money(BigDecimal.ZERO));
        assertEquals("₹999.50", Format.money(new BigDecimal("999.5")));
        assertEquals("₹51,300.00", Format.money(new BigDecimal("51300")));
        assertEquals("₹1,23,456.00", Format.money(new BigDecimal("123456")));
        assertEquals("−₹1,23,45,678.90", Format.money(new BigDecimal("-12345678.90")));
    }

    @Test
    void formatsCountsAndPercentages() {
        assertEquals("10,00,000", Format.count(1_000_000));
        assertEquals("10%", Format.percent(new BigDecimal("10.00")));
        assertEquals("−2.5%", Format.percent(new BigDecimal("-2.50")));
        assertEquals("–", Format.percent(null));
    }
}
