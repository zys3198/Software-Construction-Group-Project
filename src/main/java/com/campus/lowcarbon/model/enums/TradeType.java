package com.campus.lowcarbon.model.enums;

public enum TradeType {
    SELL("售卖"),
    EXCHANGE("交换");

    private final String label;

    TradeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static TradeType fromDb(String value) {
        return value == null ? null : TradeType.valueOf(value);
    }
}
