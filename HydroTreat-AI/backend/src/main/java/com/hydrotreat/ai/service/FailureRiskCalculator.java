package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Equipment;

import java.time.Duration;
import java.time.Instant;

/**
 * Transparent engineering heuristic for equipment failure risk.
 * It is not a certified predictive-maintenance model; it combines condition score,
 * runtime, time since maintenance and open work orders into a 0-1 prioritisation score.
 */
public final class FailureRiskCalculator {

    private FailureRiskCalculator() {
    }

    public static double estimate(Equipment equipment, long openWorkOrders) {
        double condition = equipment.getConditionScore() == null ? 100 : equipment.getConditionScore();
        double conditionRisk = (100.0 - condition) / 100.0;
        double runtimeRisk = Math.min(1.0, (equipment.getRuntimeHours() == null ? 0 : equipment.getRuntimeHours())
                % 20000 / 20000.0);
        double maintenanceRisk = 0.0;
        if (equipment.getLastMaintenanceAt() != null) {
            long days = Duration.between(equipment.getLastMaintenanceAt(), Instant.now()).toDays();
            maintenanceRisk = Math.min(1.0, Math.max(0, days) / 365.0);
        } else {
            maintenanceRisk = 0.5;
        }
        double workOrderRisk = Math.min(1.0, openWorkOrders * 0.2);
        double raw = conditionRisk * 0.45 + runtimeRisk * 0.20 + maintenanceRisk * 0.20 + workOrderRisk * 0.15;
        return Math.round(Math.max(0, Math.min(1, raw)) * 1000.0) / 1000.0;
    }
}
