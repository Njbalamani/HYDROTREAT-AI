package com.hydrotreat.ai.web.dto;

import java.time.Instant;
import java.util.List;

public final class TwinDtos {

    private TwinDtos() {
    }

    public record PlantRef(Long id, String code, String name, String location, String jurisdiction,
                           Double designCapacityM3d, String timezone, String description) {
    }

    public record EquipmentCard(Long id, String tag, String name, String equipmentType, Object status,
                                Double conditionScore, Double runtimeHours, Instant lastMaintenanceAt,
                                Double failureRisk) {
    }

    public record SensorCard(Long id, String tag, String name, String measurementType, String unit,
                             Double minValid, Double maxValid, Object status, java.time.LocalDate calibrationDueAt,
                             Double lastValue, Instant lastRecordedAt, String qualityFlag, Boolean synthetic) {
    }

    public record UnitCard(Long id, String code, String name, String unitType, String modelRef,
                           String glbModelKey, Double capacityM3, Object status,
                           double[] position, List<EquipmentCard> equipment, List<String> sensorTags) {
    }

    public record StageCard(Long id, String code, String name, String stageType, Integer sequenceNo,
                            String description, Double targetEfficiency, List<UnitCard> units,
                            List<SensorCard> sensors) {
    }

    public record FlowLink(String fromStageCode, String toStageCode, String kind, String label) {
    }

    public record CameraAnchor(String stageCode, double[] position, double[] target) {
    }

    public record TwinResponse(PlantRef plant, List<StageCard> stages, List<SensorCard> sensors,
                               List<FlowLink> flowLinks, List<CameraAnchor> cameraAnchors,
                               Instant latestReadingAt, String disclaimer) {
    }
}
