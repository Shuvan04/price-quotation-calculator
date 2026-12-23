package com.quotecalc.data;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;

/** The cost price is internal, so it is left out of the JSON that quote requests return. */
public record Product(int id, String name, BigDecimal unitPrice, @JsonIgnore BigDecimal costPrice) {
    public int getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getCostPrice() { return costPrice; }
}
