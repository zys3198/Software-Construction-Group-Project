package com.campus.lowcarbon.pattern;

import com.campus.lowcarbon.config.ConfigManager;

/**
 * 默认信用规则：初始 100 分，按最近评价平均分调整。
 * 阈值与增减分配置在 credit.threshold.*、credit.delta.*，最终截断到信用分上下限。
 */
public final class DefaultCreditStrategy implements CreditStrategy {

    private final Rule rule;

    public DefaultCreditStrategy() {
        this(fromConfig(ConfigManager.getInstance()));
    }

    DefaultCreditStrategy(Rule rule) {
        this.rule = new Rule(
                Math.max(0, Math.min(100, rule.min())),
                Math.max(0, Math.min(100, rule.max())),
                rule.excellentThreshold(),
                rule.goodThreshold(),
                rule.fairThreshold(),
                rule.poorThreshold(),
                rule.excellentDelta(),
                rule.goodDelta(),
                rule.fairDelta(),
                rule.poorDelta(),
                rule.badDelta());
        if (this.rule.min() > this.rule.max()) {
            throw new IllegalStateException("信用分下限不能大于上限");
        }
        if (this.rule.excellentThreshold() <= this.rule.goodThreshold()
                || this.rule.goodThreshold() <= this.rule.fairThreshold()
                || this.rule.fairThreshold() <= this.rule.poorThreshold()) {
            throw new IllegalStateException(
                    "信用阈值配置必须严格递减：excellent > good > fair > poor");
        }
    }

    private static Rule fromConfig(ConfigManager config) {
        return new Rule(
                config.getInt("credit.min", 0),
                config.getInt("credit.max", 100),
                config.getDouble("credit.threshold.excellent", 4.5),
                config.getDouble("credit.threshold.good", 4.0),
                config.getDouble("credit.threshold.fair", 3.0),
                config.getDouble("credit.threshold.poor", 2.0),
                config.getInt("credit.delta.excellent", 5),
                config.getInt("credit.delta.good", 2),
                config.getInt("credit.delta.fair", 0),
                config.getInt("credit.delta.poor", -3),
                config.getInt("credit.delta.bad", -5));
    }

    @Override
    public int adjust(int currentCredit, double recentAverageRating) {
        if (recentAverageRating <= 0) {
            return currentCredit;
        }
        return Math.max(rule.min(), Math.min(rule.max(),
                currentCredit + rule.delta(recentAverageRating)));
    }

    record Rule(int min, int max,
                double excellentThreshold, double goodThreshold,
                double fairThreshold, double poorThreshold,
                int excellentDelta, int goodDelta, int fairDelta,
                int poorDelta, int badDelta) {

        int delta(double rating) {
            if (rating >= excellentThreshold) {
                return excellentDelta;
            }
            if (rating >= goodThreshold) {
                return goodDelta;
            }
            if (rating >= fairThreshold) {
                return fairDelta;
            }
            if (rating >= poorThreshold) {
                return poorDelta;
            }
            return badDelta;
        }
    }
}
