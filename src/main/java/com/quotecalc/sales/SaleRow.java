package com.quotecalc.sales;

/** One incoming sale as text, from CSV or JSON, before validation. */
public record SaleRow(String saleRef, String soldOn, String product, String customer,
                      String quantity, String unitPrice) {}
