package com.hydrotreat.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.DomainEnums.MeasurementType;
import com.hydrotreat.ai.domain.DomainEnums.PredictionType;
import com.hydrotreat.ai.domain.ProcessPrediction;
import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.SensorReading;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.TreatmentProcessRecord;
import com.hydrotreat.ai.domain.TreatmentStage;
import com.hydrotreat.ai.repository.ProcessPredictionRepository;
import com.hydrotreat.ai.repository.SensorReadingRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.TreatmentProcessRecordRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class PredictionService {

    private record TypeMapping(String path, PredictionType type, String defaultTarget, String defaultUnit) {
    }

    private static final Map<String, TypeMapping> TYPES = Map.of(
            "water-quality", new TypeMapping("water-quality", PredictionType.WATER_QUALITY, "cod_out_mg_l", "mg/L"),
            "anomaly", new TypeMapping("anomaly", PredictionType.ANOMALY, "anomaly_score", "score"),
            "performance", new TypeMapping("performance", PredictionType.PERFORMANCE, "cod_removal_pct", "%"),
            "discharge-risk", new TypeMapping("discharge-risk", PredictionType.DISCHARGE_RISK, "discharge_risk", "probability"),
            "trend", new TypeMapping("trend", PredictionType.TREND, "cod_out_trend", "mg/L/h")
    );

    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final SensorRepository sensors;
    private final SensorReadingRepository readings;
    private final TreatmentProcessRecordRepository processRecords;
    private final ProcessPredictionRepository predictions;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public PredictionService(TreatmentPlantRepository plants, TreatmentStageRepository stages,
                             SensorRepository sensors, SensorReadingRepository readings,
                             TreatmentProcessRecordRepository processRecords,
                             ProcessPredictionRepository predictions, AiClient aiClient,
                             ObjectMapper objectMapper) {
        this.plants = plants;
        this.stages = stages;
        this.sensors = sensors;
        this.readings = readings;
        this.processRecords = processRecords;
        this.predictions = predictions;
        this.aiClient = aiClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<ApiDtos.PredictionDto> predict(Long plantId, String typeKey, ApiDtos.PredictionRequest request) {
        TypeMapping mapping = TYPES.get(typeKey.toLowerCase());
        if (mapping == null) {
            throw new IllegalArgumentException("Unknown prediction type: " + typeKey);
        }
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        TreatmentStage stage = null;
        if (request != null && request.stageId() != null) {
            stage = stages.findById(request.stageId())
                    .orElseThrow(() -> new NoSuchElementException("Stage not found: " + request.stageId()));
            if (!stage.getPlant().getId().equals(plantId)) {
                throw new IllegalArgumentException("Stage does not belong to plant " + plantId);
            }
        }

        Map<String, Object> features = buildFeatures(plantId, stage);
        if (request != null && request.overrides() != null) {
            features.putAll(request.overrides());
        }
        int horizon = request == null || request.horizonMinutes() == null
                ? 60 : Math.max(15, Math.min(1440, request.horizonMinutes()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("plantId", plantId);
        payload.put("stageId", stage == null ? null : stage.getId());
        payload.put("horizonMinutes", horizon);
        payload.put("features", features);
        payload.put("requestedBy", "hydrotreat-backend");

        Map<String, Object> response = aiClient.predict(mapping.path(), payload);

        String modelName = nestedString(response, "model", "name", "hydrotreat-model");
        String modelVersion = nestedString(response, "model", "version", "unknown");
        Object explanations = response.get("explanations");
        String explanationJson = writeJson(Map.of(
                "explanations", explanations == null ? List.of() : explanations,
                "summary", response.getOrDefault("explanation_summary", ""),
                "disclaimer", response.getOrDefault("disclaimer", ""),
                "discharge", response.getOrDefault("discharge", Map.of()),
                "trend", response.getOrDefault("trend", Map.of()),
                "anomaly", response.getOrDefault("anomaly", Map.of())));
        String featuresJson = writeJson(features);

        List<ProcessPrediction> saved = new ArrayList<>();
        List<Map<String, Object>> predictionList = asListOfMaps(response.get("predictions"));
        if (predictionList.isEmpty()) {
            Map<String, Object> primary = asMap(response.get("primary"));
            if (!primary.isEmpty()) {
                predictionList = List.of(primary);
            }
        }
        if (predictionList.isEmpty()) {
            throw new IllegalStateException("AI service returned no prediction payload");
        }

        for (Map<String, Object> item : predictionList) {
            ProcessPrediction prediction = new ProcessPrediction();
            prediction.setPlant(plant);
            prediction.setStage(stage);
            prediction.setPredictionType(mapping.type());
            prediction.setModelName(modelName);
            prediction.setModelVersion(modelVersion);
            prediction.setTargetParameter(stringOr(item.get("parameter"), mapping.defaultTarget()));
            prediction.setPredictedValue(doubleOrNull(item.get("value")));
            prediction.setUnit(stringOr(item.get("unit"), mapping.defaultUnit()));
            prediction.setConfidence(clamp01(doubleOrNull(item.get("confidence"))));
            prediction.setHorizonMinutes(horizon);
            prediction.setFeaturesJson(featuresJson);
            prediction.setExplanationJson(explanationJson);
            prediction.setSynthetic(true);
            prediction.setReviewed(false);
            saved.add(predictions.save(prediction));
        }
        return saved.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.PredictionDto> history(Long plantId, String typeKey) {
        PredictionType type = typeKey == null ? null : TYPES.get(typeKey.toLowerCase()) == null
                ? null : TYPES.get(typeKey.toLowerCase()).type();
        List<ProcessPrediction> list = type == null
                ? predictions.findTop50ByPlantIdOrderByCreatedAtDesc(plantId)
                : predictions.findTop50ByPlantIdAndPredictionTypeOrderByCreatedAtDesc(plantId, type);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public ApiDtos.PredictionDto review(Long predictionId, Boolean approved, String note, String actor) {
        ProcessPrediction prediction = predictions.findById(predictionId)
                .orElseThrow(() -> new NoSuchElementException("Prediction not found: " + predictionId));
        prediction.setReviewed(true);
        String prefix = Boolean.TRUE.equals(approved) ? "Accepted: " : "Flagged: ";
        prediction.setReviewNote(prefix + (note == null ? "" : note) + " (reviewed by " + actor + ")");
        return toDto(predictions.save(prediction));
    }

    private Map<String, Object> buildFeatures(Long plantId, TreatmentStage stage) {
        Map<String, Object> features = new LinkedHashMap<>();
        Map<MeasurementType, SensorReading> latestByType = new LinkedHashMap<>();
        List<Sensor> plantSensors = sensors.findByPlantIdOrderByTagAsc(plantId);
        for (Sensor sensor : plantSensors) {
            List<SensorReading> latest = readings.findLatestForSensor(sensor.getId(),
                    org.springframework.data.domain.PageRequest.of(0, 1));
            if (!latest.isEmpty()) {
                latestByType.merge(sensor.getMeasurementType(), latest.get(0),
                        (a, b) -> a.getRecordedAt().isAfter(b.getRecordedAt()) ? a : b);
            }
        }
        put(latestByType, MeasurementType.PH, features, "ph");
        put(latestByType, MeasurementType.TEMPERATURE, features, "temperature_c");
        put(latestByType, MeasurementType.TURBIDITY, features, "turbidity_ntu");
        put(latestByType, MeasurementType.DISSOLVED_OXYGEN, features, "dissolved_oxygen_mg_l");
        put(latestByType, MeasurementType.CONDUCTIVITY, features, "conductivity_us_cm");
        put(latestByType, MeasurementType.FLOW_RATE, features, "flow_rate_m3h");
        put(latestByType, MeasurementType.COD, features, "cod_in_mg_l");
        put(latestByType, MeasurementType.BOD, features, "bod_in_mg_l");
        put(latestByType, MeasurementType.TSS, features, "tss_in_mg_l");
        put(latestByType, MeasurementType.AMMONIA_N, features, "ammonia_n_mg_l");
        put(latestByType, MeasurementType.ENERGY, features, "energy_kwh");

        TreatmentProcessRecord record = stage == null
                ? processRecords.findFirstByPlantIdOrderByRecordedAtDesc(plantId).orElse(null)
                : processRecords.findFirstByStageIdOrderByRecordedAtDesc(stage.getId()).orElse(null);
        if (record != null) {
            putIfAbsent(features, "inflow_m3h", record.getInfluentFlowM3h());
            putIfAbsent(features, "ph", record.getPh());
            putIfAbsent(features, "cod_in_mg_l", record.getCodIn());
            putIfAbsent(features, "bod_in_mg_l", record.getBodIn());
            putIfAbsent(features, "tss_in_mg_l", record.getTssIn());
            putIfAbsent(features, "dissolved_oxygen_mg_l", record.getDissolvedOxygen());
            putIfAbsent(features, "energy_kwh", record.getEnergyKwh());
            putIfAbsent(features, "chemical_dose_kg", record.getChemicalDoseKg());
        }
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        features.put("hour_of_day", now.getHour());
        features.put("day_of_week", now.getDayOfWeek().getValue());
        return features;
    }

    private void put(Map<MeasurementType, SensorReading> source, MeasurementType type,
                     Map<String, Object> target, String feature) {
        SensorReading reading = source.get(type);
        if (reading != null) {
            target.put(feature, reading.getValue());
        }
    }

    private void putIfAbsent(Map<String, Object> target, String key, Double value) {
        if (value != null && !target.containsKey(key)) {
            target.put(key, value);
        }
    }

    private ApiDtos.PredictionDto toDto(ProcessPrediction p) {
        return new ApiDtos.PredictionDto(p.getId(), p.getPlant().getId(),
                p.getStage() == null ? null : p.getStage().getId(), p.getPredictionType().name(),
                p.getModelName(), p.getModelVersion(), p.getTargetParameter(), p.getPredictedValue(),
                p.getUnit(), p.getConfidence(), p.getHorizonMinutes(), parse(p.getFeaturesJson()),
                parse(p.getExplanationJson()), p.isSynthetic(), p.isReviewed(), p.getReviewNote(),
                p.getCreatedAt());
    }

    private Object parse(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (IOException e) {
            return Map.of("unparseable", true);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            return "{}";
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asListOfMaps(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                out.add((Map<String, Object>) map);
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private String nestedString(Map<String, Object> root, String parent, String child, String fallback) {
        Object parentValue = root.get(parent);
        if (parentValue instanceof Map<?, ?> map) {
            Object value = ((Map<String, Object>) map).get(child);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return fallback;
    }

    private String stringOr(Object value, String fallback) {
        return value == null ? fallback : String.valueOf(value);
    }

    private Double doubleOrNull(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return null;
    }

    private Double clamp01(Double value) {
        if (value == null) {
            return null;
        }
        return Math.max(0, Math.min(1, value));
    }
}
