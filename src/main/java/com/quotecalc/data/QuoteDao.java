package com.quotecalc.data;

import com.quotecalc.pricing.PriceCalculator.Breakdown;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class QuoteDao {
    private static final String SELECT = """
            SELECT q.id, p.id, p.name, p.cost_price, c.id, c.name, c.customer_type,
                   q.quantity, q.unit_price, q.subtotal, q.quantity_discount_percent,
                   q.after_quantity_discount, q.customer_discount_percent, q.final_price
            FROM quotes q
            JOIN products p ON p.id = q.product_id
            JOIN customers c ON c.id = q.customer_id
            """;

    private final Connection db;

    public QuoteDao(Connection db) {
        this.db = db;
    }

    public Quote save(Quote quote) throws SQLException {
        String sql = """
                INSERT INTO quotes (product_id, customer_id, quantity, unit_price, subtotal,
                    quantity_discount_percent, after_quantity_discount, customer_discount_percent, final_price)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement st = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Breakdown p = quote.price();
            st.setInt(1, quote.product().id());
            st.setInt(2, quote.customer().id());
            st.setInt(3, p.quantity());
            st.setBigDecimal(4, p.unitPrice());
            st.setBigDecimal(5, p.subtotal());
            st.setBigDecimal(6, p.quantityDiscountPercent());
            st.setBigDecimal(7, p.afterQuantityDiscount());
            st.setBigDecimal(8, p.customerDiscountPercent());
            st.setBigDecimal(9, p.finalPrice());
            st.executeUpdate();
            try (ResultSet keys = st.getGeneratedKeys()) {
                keys.next();
                return new Quote(keys.getLong(1), quote.product(), quote.customer(), p);
            }
        }
    }

    public Optional<Quote> find(long id) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(SELECT + " WHERE q.id = ?")) {
            st.setLong(1, id);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Quote> recent(int limit) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(SELECT + " ORDER BY q.id DESC LIMIT ?")) {
            st.setInt(1, limit);
            try (ResultSet rs = st.executeQuery()) {
                List<Quote> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    private static Quote map(ResultSet rs) throws SQLException {
        BigDecimal unitPrice = rs.getBigDecimal(9);
        Product product = new Product(rs.getInt(2), rs.getString(3), unitPrice, rs.getBigDecimal(4));
        Customer customer = new Customer(rs.getInt(5), rs.getString(6), rs.getString(7));
        Breakdown price = new Breakdown(rs.getInt(8), unitPrice, rs.getBigDecimal(10), rs.getBigDecimal(11),
                rs.getBigDecimal(12), rs.getBigDecimal(13), rs.getBigDecimal(14));
        return new Quote(rs.getLong(1), product, customer, price);
    }
}
