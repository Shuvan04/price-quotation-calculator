package com.quotecalc.web;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Text formatting for the pages, available in JSP as f:money, f:count and f:percent. */
public final class Format {
    private Format() {}

    /** Indian grouping, for example ₹12,34,567.50. Java's own en_IN format groups by thousands only. */
    public static String money(BigDecimal amount) {
        if (amount == null) return "–";
        String[] parts = amount.abs().setScale(2, RoundingMode.HALF_UP).toPlainString().split("\\.");
        return (amount.signum() < 0 ? "−₹" : "₹") + group(parts[0]) + "." + parts[1];
    }

    public static String count(long value) {
        return (value < 0 ? "−" : "") + group(Long.toString(Math.abs(value)));
    }

    public static String percent(BigDecimal value) {
        if (value == null) return "–";
        String digits = value.abs().stripTrailingZeros().toPlainString();
        return (value.signum() < 0 ? "−" : "") + digits + "%";
    }

    private static String group(String digits) {
        if (digits.length() <= 3) return digits;
        int split = digits.length() - 3;
        return digits.substring(0, split).replaceAll("(?<=\\d)(?=(\\d\\d)+$)", ",") + "," + digits.substring(split);
    }
}
