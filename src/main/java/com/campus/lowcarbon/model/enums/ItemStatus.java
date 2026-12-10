package com.campus.lowcarbon.model.enums;

public enum ItemStatus {
    ON_SALE("在售/可交换"),
    LOCKED("沟通锁定"),
    COMPLETED("已成交/已交换"),
    OFF_SHELF("已下架"),
    VIOLATED("违规下架");

    private final String label;

    ItemStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isVisibleInMarket() {
        return this == ON_SALE;
    }

    public static ItemStatus fromDb(String value) {
        return ItemStatus.valueOf(value);
    }

    @Override
    public String toString() {
        return label;
    }
}
