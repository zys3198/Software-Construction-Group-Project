package com.campus.lowcarbon.model.enums;

public enum CategoryStatus {
    ACTIVE("启用"),
    DISABLED("停用");

    private final String label;

    CategoryStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CategoryStatus fromDb(String value) {
        return CategoryStatus.valueOf(value);
    }

    @Override
    public String toString() {
        return label;
    }
}
