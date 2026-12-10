package com.campus.lowcarbon.model.enums;

public enum FlowStatus {
    PENDING("待确认"),
    NEGOTIATING("沟通中"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    FlowStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == PENDING || this == NEGOTIATING;
    }

    public static FlowStatus fromDb(String value) {
        return FlowStatus.valueOf(value);
    }

    @Override
    public String toString() {
        return label;
    }
}
