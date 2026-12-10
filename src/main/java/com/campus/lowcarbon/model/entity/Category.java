package com.campus.lowcarbon.model.entity;

import com.campus.lowcarbon.model.enums.CategoryStatus;

import java.time.LocalDateTime;

public class Category {
    private long id;
    private String name;
    private String description;
    private double co2Factor;
    private CategoryStatus status = CategoryStatus.ACTIVE;
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getCo2Factor() {
        return co2Factor;
    }

    public void setCo2Factor(double co2Factor) {
        this.co2Factor = co2Factor;
    }

    public CategoryStatus getStatus() {
        return status;
    }

    public void setStatus(CategoryStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return name;
    }
}
