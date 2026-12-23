package com.quotecalc.data;

public record Customer(int id, String name, String type) {
    public int getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
}
