package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.ComplianceRule;
import com.hydrotreat.ai.domain.DomainEnums.LimitStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WaterQualityCalculatorTest {

    @Test
    void removalPercentCalculatesAndClamps() {
        assertThat(WaterQualityCalculator.removalPercent(400.0, 40.0)).isEqualTo(90.0);
        assertThat(WaterQualityCalculator.removalPercent(100.0, 120.0)).isEqualTo(-20.0);
        assertThat(WaterQualityCalculator.removalPercent(null, 20.0)).isNull();
        assertThat(WaterQualityCalculator.removalPercent(0.0, 20.0)).isNull();
        assertThat(WaterQualityCalculator.removalPercent(Double.NaN, 20.0)).isNull();
    }

    @Test
    void evaluateLimitHandlesMinMaxAndUnknown() {
        ComplianceRule rule = new ComplianceRule();
        rule.setMinValue(6.5);
        rule.setMaxValue(8.5);

        assertThat(WaterQualityCalculator.evaluateLimit(7.2, rule)).isEqualTo(LimitStatus.WITHIN_LIMIT);
        assertThat(WaterQualityCalculator.evaluateLimit(6.4, rule)).isEqualTo(LimitStatus.EXCEEDED);
        assertThat(WaterQualityCalculator.evaluateLimit(8.6, rule)).isEqualTo(LimitStatus.EXCEEDED);
        assertThat(WaterQualityCalculator.evaluateLimit(null, rule)).isEqualTo(LimitStatus.UNKNOWN);
        assertThat(WaterQualityCalculator.evaluateLimit(7.0, null)).isEqualTo(LimitStatus.UNKNOWN);
    }

    @Test
    void performanceIndexWeightsAvailableIndicators() {
        assertThat(WaterQualityCalculator.performanceIndex(90.0, 80.0, 70.0)).isEqualTo(82.5);
        assertThat(WaterQualityCalculator.performanceIndex(null, null, null)).isZero();
        assertThat(WaterQualityCalculator.performanceIndex(120.0, -10.0, 50.0)).isEqualTo(55.0);
    }
}
