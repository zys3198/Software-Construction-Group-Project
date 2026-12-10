package com.campus.lowcarbon.pattern;

/**
 * 信用分调整策略：便于替换算法与单元测试。
 */
public interface CreditStrategy {

    int adjust(int currentCredit, double recentAverageRating);
}
