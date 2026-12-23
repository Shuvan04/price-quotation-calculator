package com.quotecalc.sales;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Revenue, cost, profit and margin, grouped by product or by customer. */
public final class MarginReport {
    public record Line(String name, long units, BigDecimal revenue, BigDecimal cost,
                       BigDecimal profit, BigDecimal marginPercent) {
        public String getName() { return name; }
        public long getUnits() { return units; }
        public BigDecimal getRevenue() { return revenue; }
        public BigDecimal getCost() { return cost; }
        public BigDecimal getProfit() { return profit; }
        public BigDecimal getMarginPercent() { return marginPercent; }
    }

    private static final String SQL = """
            SELECT d.name,
                   SUM(s.quantity),
                   SUM(s.quantity * s.unit_price),
                   SUM(s.quantity * s.unit_cost),
                   SUM(s.quantity * (s.unit_price - s.unit_cost)) AS profit,
                   ROUND(100 * SUM(s.quantity * (s.unit_price - s.unit_cost))
                         / NULLIF(SUM(s.quantity * s.unit_price), 0), 2)
            FROM sales s
            JOIN %s d ON d.id = s.%s
            GROUP BY d.id, d.name
            ORDER BY profit DESC, d.name
            """;

    private MarginReport() {}

    public static List<Line> byProduct(Connection db) throws SQLException {
        return run(db, SQL.formatted("products", "product_id"));
    }

    public static List<Line> byCustomer(Connection db) throws SQLException {
        return run(db, SQL.formatted("customers", "customer_id"));
    }

    /** All the lines of one report added together. The margin is null, as in the report, when nothing was charged. */
    public static Line total(List<Line> lines) {
        BigDecimal revenue = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        long units = 0;
        for (Line line : lines) {
            units += line.units();
            revenue = revenue.add(line.revenue());
            cost = cost.add(line.cost());
        }
        BigDecimal profit = revenue.subtract(cost);
        BigDecimal margin = revenue.signum() == 0 ? null
                : profit.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, RoundingMode.HALF_UP);
        return new Line("Total", units, revenue, cost, profit, margin);
    }

    private static List<Line> run(Connection db, String sql) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            List<Line> lines = new ArrayList<>();
            while (rs.next()) {
                lines.add(new Line(rs.getString(1), rs.getLong(2), rs.getBigDecimal(3),
                        rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6)));
            }
            return lines;
        }
    }
}
