package com.quotecalc.data;

import com.quotecalc.pricing.PriceCalculator.QuantityRule;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Products, customers and discount rules. */
public final class CatalogDao {
    private static final String PRODUCTS = "SELECT id, name, unit_price, cost_price FROM products";
    private static final String CUSTOMERS = "SELECT id, name, customer_type FROM customers";

    private final Connection db;

    public CatalogDao(Connection db) {
        this.db = db;
    }

    public List<Product> products() throws SQLException {
        try (PreparedStatement st = db.prepareStatement(PRODUCTS + " ORDER BY name");
             ResultSet rs = st.executeQuery()) {
            List<Product> list = new ArrayList<>();
            while (rs.next()) list.add(product(rs));
            return list;
        }
    }

    public Optional<Product> product(int id) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(PRODUCTS + " WHERE id = ?")) {
            st.setInt(1, id);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? Optional.of(product(rs)) : Optional.empty();
            }
        }
    }

    public List<Customer> customers() throws SQLException {
        try (PreparedStatement st = db.prepareStatement(CUSTOMERS + " ORDER BY name");
             ResultSet rs = st.executeQuery()) {
            List<Customer> list = new ArrayList<>();
            while (rs.next()) list.add(customer(rs));
            return list;
        }
    }

    public Optional<Customer> customer(int id) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(CUSTOMERS + " WHERE id = ?")) {
            st.setInt(1, id);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? Optional.of(customer(rs)) : Optional.empty();
            }
        }
    }

    public List<QuantityRule> quantityRules() throws SQLException {
        try (PreparedStatement st = db.prepareStatement(
                     "SELECT min_quantity, percent FROM quantity_discounts ORDER BY min_quantity");
             ResultSet rs = st.executeQuery()) {
            List<QuantityRule> list = new ArrayList<>();
            while (rs.next()) list.add(new QuantityRule(rs.getInt(1), rs.getBigDecimal(2)));
            return list;
        }
    }

    public BigDecimal customerDiscount(String type) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(
                "SELECT percent FROM customer_type_discounts WHERE customer_type = ?")) {
            st.setString(1, type);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    public void addProduct(String name, BigDecimal unitPrice, BigDecimal costPrice) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(
                "INSERT INTO products (name, unit_price, cost_price) VALUES (?, ?, ?)")) {
            st.setString(1, name);
            st.setBigDecimal(2, unitPrice);
            st.setBigDecimal(3, costPrice);
            st.executeUpdate();
        }
    }

    public void addCustomer(String name, String type) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(
                "INSERT INTO customers (name, customer_type) VALUES (?, ?)")) {
            st.setString(1, name);
            st.setString(2, type);
            st.executeUpdate();
        }
    }

    private static Product product(ResultSet rs) throws SQLException {
        return new Product(rs.getInt(1), rs.getString(2), rs.getBigDecimal(3), rs.getBigDecimal(4));
    }

    private static Customer customer(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt(1), rs.getString(2), rs.getString(3));
    }
}
