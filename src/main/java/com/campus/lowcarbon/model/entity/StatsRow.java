package com.campus.lowcarbon.model.entity;

public record StatsRow(
        String scope,
        String category,
        long publishCount,
        long completedCount,
        long favoriteCount,
        long sellCount,
        long exchangeCount,
        double co2,
        String generatedAt
) {
}
