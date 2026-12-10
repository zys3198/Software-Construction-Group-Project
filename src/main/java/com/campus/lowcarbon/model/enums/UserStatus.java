package com.campus.lowcarbon.model.enums;

public enum UserStatus {
    ACTIVE("正常"),
    DISABLED("已禁用");

    private final String label;

    UserStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static UserStatus fromDb(String value) {
        return UserStatus.valueOf(value);
    }

    @Override
    public String toString() {
        return label;
    }
}
