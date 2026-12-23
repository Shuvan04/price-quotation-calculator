package com.quotecalc.sales;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Validates rows and stores them. Bad rows are reported and the good ones are still imported. */
public final class SalesImporter {
    public record Result(int imported, int duplicates, List<String> errors) {
        public int getImported() { return imported; }
        public int getDuplicates() { return duplicates; }
        public List<String> getErrors() { return errors; }
    }

    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

    private SalesImporter() {}

    public static Result importRows(Connection db, List<SaleRow> rows) throws SQLException {
        int imported = 0;
        int duplicates = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            try {
                if (insert(db, rows.get(i))) imported++;
                else duplicates++;
            } catch (IllegalArgumentException e) {
                errors.add("Row " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new Result(imported, duplicates, errors);
    }

    /** Returns false when the sale reference is already stored. */
    private static boolean insert(Connection db, SaleRow row) throws SQLException {
        if (row == null) throw new IllegalArgumentException("row is empty");
        String ref = required(row.saleRef(), "sale_ref");
        if (ref.length() > 50) throw new IllegalArgumentException("sale_ref is longer than 50 characters");
        LocalDate soldOn = date(required(row.soldOn(), "sold_on"));
        int quantity = quantity(required(row.quantity(), "quantity"));
        BigDecimal unitPrice = price(required(row.unitPrice(), "unit_price"));
        if (exists(db, ref)) return false;

        int productId;
        BigDecimal unitCost;
        String product = required(row.product(), "product");
        try (PreparedStatement st = db.prepareStatement("SELECT id, cost_price FROM products WHERE name = ?")) {
            st.setString(1, product);
            try (ResultSet rs = st.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("unknown product " + product);
                productId = rs.getInt(1);
                unitCost = rs.getBigDecimal(2);
            }
        }
        int customerId;
        String customer = required(row.customer(), "customer");
        try (PreparedStatement st = db.prepareStatement("SELECT id FROM customers WHERE name = ?")) {
            st.setString(1, customer);
            try (ResultSet rs = st.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("unknown customer " + customer);
                customerId = rs.getInt(1);
            }
        }
        try (PreparedStatement st = db.prepareStatement("""
                INSERT INTO sales (sale_ref, sold_on, product_id, customer_id, quantity, unit_price, unit_cost)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)) {
            st.setString(1, ref);
            st.setDate(2, Date.valueOf(soldOn));
            st.setInt(3, productId);
            st.setInt(4, customerId);
            st.setInt(5, quantity);
            st.setBigDecimal(6, unitPrice);
            st.setBigDecimal(7, unitCost);
            st.executeUpdate();
        }
        return true;
    }

    private static boolean exists(Connection db, String ref) throws SQLException {
        try (PreparedStatement st = db.prepareStatement("SELECT 1 FROM sales WHERE sale_ref = ?")) {
            st.setString(1, ref);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("sold_on must be a date like 2026-12-31, not " + text);
        }
    }

    private static int quantity(String text) {
        try {
            int quantity = Integer.parseInt(text);
            if (quantity > 0) return quantity;
        } catch (NumberFormatException e) {
            // Reported below with the same message.
        }
        throw new IllegalArgumentException("quantity must be a whole number above 0, not " + text);
    }

    private static BigDecimal price(String text) {
        try {
            BigDecimal price = new BigDecimal(text);
            if (price.signum() >= 0 && price.compareTo(MAX_PRICE) <= 0 && price.scale() <= 2) return price;
        } catch (NumberFormatException e) {
            // Reported below with the same message.
        }
        throw new IllegalArgumentException("unit_price must be a number, 0 or more, with at most 2 decimals, not " + text);
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is missing");
        return value.strip();
    }
}
