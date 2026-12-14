package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Equipment;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

class FailureRiskCalculatorTest {

    @Test
    void riskIncreasesWithPoorConditionAndOpenWorkOrders() {
        Equipment healthy = new Equipment();
        healthy.setConditionScore(98.0);
        healthy.setRuntimeHours(500.0);
        healthy.setLastMaintenanceAt(Instant.now().minus(10, ChronoUnit.DAYS));

        Equipment degraded = new Equipment();
        degraded.setConditionScore(45.0);
        degraded.setRuntimeHours(19500.0);
        degraded.setLastMaintenanceAt(Instant.now().minus(320, ChronoUnit.DAYS));

        double healthyRisk = FailureRiskCalculator.estimate(healthy, 0);
        double degradedRisk = FailureRiskCalculator.estimate(degraded, 3);

        assertThat(healthyRisk).isBetween(0.0, 0.25);
        assertThat(degradedRisk).isBetween(0.6, 1.0);
        assertThat(degradedRisk).isGreaterThan(healthyRisk);
    }

    @Test
    void riskIsBoundedAndHandlesMissingValues() {
        Equipment equipment = new Equipment();
        double risk = FailureRiskCalculator.estimate(equipment, 50);
        assertThat(risk).isBetween(0.0, 1.0);
    }
}
