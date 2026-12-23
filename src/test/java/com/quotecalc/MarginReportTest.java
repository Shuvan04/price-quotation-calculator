package com.quotecalc;

import com.quotecalc.sales.MarginReport;
import com.quotecalc.sales.MarginReport.Line;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MarginReportTest {
    private static Line line(long units, String revenue, String cost) {
        return new Line("x", units, new BigDecimal(revenue), new BigDecimal(cost), null, null);
    }

    @Test
    void totalMarginComesFromTheTotalsNotAnAverageOfMargins() {
        // The margins are 50% and 10%. Their average would be 30%.
        Line total = MarginReport.total(List.of(line(1, "100.00", "50.00"), line(9, "900.00", "810.00")));
        assertEquals(10, total.units());
        assertEquals(new BigDecimal("1000.00"), total.revenue());
        assertEquals(new BigDecimal("140.00"), total.profit());
        assertEquals(new BigDecimal("14.00"), total.marginPercent());
    }

    @Test
    void lossesAndFreeSalesDoNotBreakIt() {
        assertEquals(new BigDecimal("-25.00"), MarginReport.total(List.of(line(1, "80.00", "100.00"))).marginPercent());
        assertNull(MarginReport.total(List.of(line(5, "0.00", "10.00"))).marginPercent());
        assertNull(MarginReport.total(List.of()).marginPercent());
    }
}
