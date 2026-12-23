package com.quotecalc.data;

import com.quotecalc.pricing.PriceCalculator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;

/** Looks up the product, customer and rules, then prices them. */
public final class QuoteService {
    private QuoteService() {}

    public static Quote price(Connection db, int productId, int customerId, int quantity) throws SQLException {
        CatalogDao catalog = new CatalogDao(db);
        Product product = catalog.product(productId)
                .orElseThrow(() -> new NoSuchElementException("No product with id " + productId));
        Customer customer = catalog.customer(customerId)
                .orElseThrow(() -> new NoSuchElementException("No customer with id " + customerId));
        return new Quote(null, product, customer, PriceCalculator.calculate(product.unitPrice(), quantity,
                catalog.quantityRules(), catalog.customerDiscount(customer.type())));
    }
}
