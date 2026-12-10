package com.campus.lowcarbon.model.entity;

/**
 * 一条推荐结果：物品、匹配得分与可读的推荐理由。
 */
public record Recommendation(Item item, long score, String reason) {
}
