package com.campus.lowcarbon.model.enums;

public enum ItemSort {
    LATEST("最新发布"),
    PRICE_ASC("价格从低到高"),
    PRICE_DESC("价格从高到低");

    private final String label;

    ItemSort(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
