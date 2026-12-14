package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Equipment;
import com.hydrotreat.ai.domain.MaintenanceOrder;
import com.hydrotreat.ai.domain.ProcessUnit;
import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.TreatmentStage;
import com.hydrotreat.ai.repository.EquipmentRepository;
import com.hydrotreat.ai.repository.MaintenanceOrderRepository;
import com.hydrotreat.ai.repository.ProcessUnitRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.web.dto.TwinDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class PlantTwinService {

    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final ProcessUnitRepository units;
    private final EquipmentRepository equipment;
    private final SensorRepository sensors;
    private final MaintenanceOrderRepository workOrders;
    private final SensorService sensorService;

    public PlantTwinService(TreatmentPlantRepository plants, TreatmentStageRepository stages,
                            ProcessUnitRepository units, EquipmentRepository equipment, SensorRepository sensors,
                            MaintenanceOrderRepository workOrders, SensorService sensorService) {
        this.plants = plants;
        this.stages = stages;
        this.units = units;
        this.equipment = equipment;
        this.sensors = sensors;
        this.workOrders = workOrders;
        this.sensorService = sensorService;
    }

    @Transactional(readOnly = true)
    public TwinDtos.TwinResponse twin(Long plantId) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        List<TreatmentStage> stageList = stages.findByPlantIdOrderBySequenceNoAsc(plantId);
        List<TwinDtos.SensorCard> sensorCards = sensorService.cardsForPlant(plantId);
        Map<Long, List<Sensor>> unitSensors = new HashMap<>();
        for (Sensor sensor : sensors.findByPlantIdOrderByTagAsc(plantId)) {
            if (sensor.getProcessUnit() != null) {
                unitSensors.computeIfAbsent(sensor.getProcessUnit().getId(), k -> new ArrayList<>()).add(sensor);
            }
        }

        List<TwinDtos.StageCard> stageCards = new ArrayList<>();
        for (TreatmentStage stage : stageList) {
            List<ProcessUnit> stageUnits = units.findByStageIdOrderByCodeAsc(stage.getId());
            List<TwinDtos.UnitCard> unitCards = new ArrayList<>();
            for (ProcessUnit unit : stageUnits) {
                List<TwinDtos.EquipmentCard> equipmentCards = new ArrayList<>();
                for (Equipment eq : equipment.findByProcessUnitIdOrderByTagAsc(unit.getId())) {
                    long eqOpen = workOrders.countByEquipmentIdAndStatusIn(eq.getId(),
                            List.of(com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.OPEN,
                                    com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.SCHEDULED,
                                    com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.IN_PROGRESS));
                    double risk = FailureRiskCalculator.estimate(eq, eqOpen);
                    equipmentCards.add(new TwinDtos.EquipmentCard(eq.getId(), eq.getTag(), eq.getName(),
                            eq.getEquipmentType(), eq.getStatus(), eq.getConditionScore(), eq.getRuntimeHours(),
                            eq.getLastMaintenanceAt(), risk));
                }
                List<String> unitSensorTags = unitSensors.getOrDefault(unit.getId(), List.of()).stream()
                        .map(Sensor::getTag).toList();
                unitCards.add(new TwinDtos.UnitCard(unit.getId(), unit.getCode(), unit.getName(), unit.getUnitType(),
                        unit.getModelRef(), unit.getGlbModelKey(), unit.getCapacityM3(), unit.getStatus(),
                        new double[]{unit.getLayoutX(), unit.getLayoutY(), unit.getLayoutZ()},
                        equipmentCards, unitSensorTags));
            }
            List<String> stageSensorTags = stageUnits.stream()
                    .flatMap(u -> unitSensors.getOrDefault(u.getId(), List.of()).stream())
                    .map(Sensor::getTag)
                    .toList();
            List<TwinDtos.SensorCard> stageSensors = sensorCards.stream()
                    .filter(card -> stageSensorTags.contains(card.tag()))
                    .toList();
            stageCards.add(new TwinDtos.StageCard(stage.getId(), stage.getCode(), stage.getName(),
                    stage.getStageType().name(), stage.getSequenceNo(), stage.getDescription(),
                    stage.getTargetEfficiency(), unitCards, stageSensors));
        }

        List<TwinDtos.FlowLink> links = new ArrayList<>();
        for (int i = 0; i < stageList.size() - 1; i++) {
            TreatmentStage from = stageList.get(i);
            TreatmentStage to = stageList.get(i + 1);
            if (from.getStageType() == com.hydrotreat.ai.domain.DomainEnums.StageType.SLUDGE_PROCESSING) {
                continue;
            }
            links.add(new TwinDtos.FlowLink(from.getCode(), to.getCode(), "WATER",
                    "Treated water " + from.getCode() + " -> " + to.getCode()));
        }
        stageList.stream()
                .filter(s -> s.getStageType() == com.hydrotreat.ai.domain.DomainEnums.StageType.SECONDARY_CLARIFICATION)
                .findFirst()
                .ifPresent(sec -> stageList.stream()
                        .filter(s -> s.getStageType() == com.hydrotreat.ai.domain.DomainEnums.StageType.SLUDGE_PROCESSING)
                        .findFirst()
                        .ifPresent(sludge -> links.add(new TwinDtos.FlowLink(sec.getCode(), sludge.getCode(),
                                "SLUDGE", "Waste activated sludge " + sec.getCode() + " -> " + sludge.getCode()))));

        List<TwinDtos.CameraAnchor> anchors = new ArrayList<>();
        for (TreatmentStage stage : stageList) {
            List<ProcessUnit> stageUnits = units.findByStageIdOrderByCodeAsc(stage.getId());
            if (stageUnits.isEmpty()) {
                continue;
            }
            ProcessUnit anchor = stageUnits.get(0);
            anchors.add(new TwinDtos.CameraAnchor(stage.getCode(),
                    new double[]{anchor.getLayoutX() - 6.5, 5.5, anchor.getLayoutZ() + 10.5},
                    new double[]{anchor.getLayoutX(), 1.6, anchor.getLayoutZ()}));
        }

        Instant latest = sensorCards.stream()
                .map(TwinDtos.SensorCard::lastRecordedAt)
                .filter(java.util.Objects::nonNull)
                .max(Instant::compareTo).orElse(null);

        return new TwinDtos.TwinResponse(
                new TwinDtos.PlantRef(plant.getId(), plant.getCode(), plant.getName(), plant.getLocation(),
                        plant.getJurisdiction(), plant.getDesignCapacityM3d(), plant.getTimezone(),
                        plant.getDescription()),
                stageCards, sensorCards, links, anchors, latest,
                "Facility geometry is schematic engineering metadata driven by database records. "
                        + "No computational fluid dynamics simulation is performed. "
                        + "Seeded and simulated readings are flagged synthetic.");
    }
}
