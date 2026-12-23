package com.quotecalc.data;

import com.quotecalc.pricing.PriceCalculator.Breakdown;

/** A priced quote. {@code id} is null until the quote has been saved. */
public record Quote(Long id, Product product, Customer customer, Breakdown price) {
    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public Customer getCustomer() { return customer; }
    public Breakdown getPrice() { return price; }
}
