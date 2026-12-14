package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.ComplianceRule;
import com.hydrotreat.ai.domain.DomainEnums.LimitStatus;

public final class WaterQualityCalculator {

    private WaterQualityCalculator() {
    }

    public static Double removalPercent(Double influent, Double effluent) {
        if (influent == null || effluent == null) {
            return null;
        }
        if (!Double.isFinite(influent) || !Double.isFinite(effluent) || influent <= 0) {
            return null;
        }
        double pct = (influent - effluent) / influent * 100.0;
        return round(Math.max(-100.0, Math.min(100.0, pct)), 2);
    }

    public static LimitStatus evaluateLimit(Double value, ComplianceRule rule) {
        if (value == null || rule == null) {
            return LimitStatus.UNKNOWN;
        }
        if (rule.getMinValue() != null && value < rule.getMinValue()) {
            return LimitStatus.EXCEEDED;
        }
        if (rule.getMaxValue() != null && value > rule.getMaxValue()) {
            return LimitStatus.EXCEEDED;
        }
        return LimitStatus.WITHIN_LIMIT;
    }

    /**
     * Dimensionless 0-100 index built from treatment stage performance indicators.
     * It is an operational heuristic for ranking, not a regulatory score.
     */
    public static double performanceIndex(Double codRemovalPct, Double bodRemovalPct, Double tssRemovalPct) {
        double[] weights = {0.45, 0.35, 0.20};
        Double[] values = {codRemovalPct, bodRemovalPct, tssRemovalPct};
        double sum = 0;
        double weightSum = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] != null) {
                sum += Math.max(0, Math.min(100, values[i])) * weights[i];
                weightSum += weights[i];
            }
        }
        return weightSum == 0 ? 0 : round(sum / weightSum, 1);
    }

    public static double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
