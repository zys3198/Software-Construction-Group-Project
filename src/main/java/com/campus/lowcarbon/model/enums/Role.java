package com.campus.lowcarbon.model.enums;

public enum Role {
    USER("普通用户"),
    ADMIN("管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public static Role fromDb(String value) {
        return Role.valueOf(value);
    }
}
