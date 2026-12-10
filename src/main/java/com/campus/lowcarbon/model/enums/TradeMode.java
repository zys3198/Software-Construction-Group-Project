package com.campus.lowcarbon.model.enums;

public enum TradeMode {
    SELL("仅售卖"),
    EXCHANGE("仅交换"),
    BOTH("售卖或交换");

    private final String label;

    TradeMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static TradeMode fromDb(String value) {
        return TradeMode.valueOf(value);
    }

    @Override
    public String toString() {
        return label;
    }
}
