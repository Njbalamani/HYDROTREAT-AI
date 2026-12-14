package com.hydrotreat.ai.config;

import com.hydrotreat.ai.domain.*;
import com.hydrotreat.ai.domain.DomainEnums.*;
import com.hydrotreat.ai.repository.*;
import com.hydrotreat.ai.service.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;

@Component
@ConditionalOnProperty(name = "hydrotreat.seed.demo-data", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private final Random random = new Random(20260101L);

    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final ProcessUnitRepository units;
    private final EquipmentRepository equipmentRepo;
    private final DeviceRepository devices;
    private final SensorRepository sensors;
    private final SensorReadingRepository readings;
    private final TreatmentProcessRecordRepository processRecords;
    private final WaterSampleRepository samples;
    private final WaterQualityResultRepository results;
    private final ComplianceRuleRepository rules;
    private final SludgeRecordRepository sludge;
    private final MaintenanceOrderRepository workOrders;
    private final EnvironmentalIncidentRepository incidents;
    private final AlertRepository alerts;
    private final AppUserRepository users;
    private final DeviceEventRepository deviceEvents;
    private final AuditLogRepository auditLogs;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DataSeeder(TreatmentPlantRepository plants, TreatmentStageRepository stages,
                      ProcessUnitRepository units, EquipmentRepository equipmentRepo, DeviceRepository devices,
                      SensorRepository sensors, SensorReadingRepository readings,
                      TreatmentProcessRecordRepository processRecords, WaterSampleRepository samples,
                      WaterQualityResultRepository results, ComplianceRuleRepository rules,
                      SludgeRecordRepository sludge, MaintenanceOrderRepository workOrders,
                      EnvironmentalIncidentRepository incidents, AlertRepository alerts,
                      AppUserRepository users, DeviceEventRepository deviceEvents, AuditLogRepository auditLogs,
                      PasswordEncoder passwordEncoder,
                      @Value("${hydrotreat.seed.demo-password}") String demoPassword) {
        this.plants = plants;
        this.stages = stages;
        this.units = units;
        this.equipmentRepo = equipmentRepo;
        this.devices = devices;
        this.sensors = sensors;
        this.readings = readings;
        this.processRecords = processRecords;
        this.samples = samples;
        this.results = results;
        this.rules = rules;
        this.sludge = sludge;
        this.workOrders = workOrders;
        this.incidents = incidents;
        this.alerts = alerts;
        this.users = users;
        this.deviceEvents = deviceEvents;
        this.auditLogs = auditLogs;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (plants.count() > 0) {
            log.info("Existing plant data detected; demo seeding skipped");
            return;
        }
        log.info("Seeding HYDROTREAT AI demonstration data (all telemetry marked synthetic)");
        seedUsers();
        TreatmentPlant plant = seedPlant();
        Map<String, TreatmentStage> stageMap = seedStages(plant);
        Map<String, ProcessUnit> unitMap = seedUnits(stageMap);
        Map<String, Device> deviceMap = seedDevices(plant);
        Map<String, Sensor> sensorMap = seedSensors(plant, unitMap, deviceMap);
        seedEquipment(unitMap);
        seedReadings(sensorMap);
        seedProcessRecords(plant, stageMap);
        seedComplianceRules(plant);
        seedSamplesAndResults(plant, stageMap);
        seedSludge(plant, stageMap);
        seedMaintenance();
        seedIncidents(plant);
        seedAlerts(plant);
        auditLogs.save(new AuditLog("system", "SYSTEM", "DEMO_DATA_SEEDED", "TreatmentPlant",
                String.valueOf(plant.getId()),
                "{\"synthetic\":true,\"note\":\"Seed data is synthetic and for demonstration only\"}", "127.0.0.1"));
        log.info("Demo seeding complete: plant={}, sensors={}, readings={}",
                plant.getCode(), sensorMap.size(), readings.count());
    }

    private void seedUsers() {
        if (users.count() > 0) {
            return;
        }
        createUser("admin", "System Administrator", Role.ADMIN);
        createUser("engineer", "Meera Nair (Process Engineer)", Role.ENGINEER);
        createUser("operator", "Daniel Okafor (Shift Operator)", Role.OPERATOR);
        createUser("viewer", "Read-only Viewer", Role.VIEWER);
    }

    private void createUser(String username, String displayName, Role role) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setPasswordHash(passwordEncoder.encode(demoPassword));
        user.setRole(role);
        user.setEnabled(true);
        users.save(user);
    }

    private TreatmentPlant seedPlant() {
        TreatmentPlant plant = new TreatmentPlant();
        plant.setCode("RWP-01");
        plant.setName("Riverside Water Reclamation Facility");
        plant.setLocation("Riverside Industrial Zone, Demo City");
        plant.setJurisdiction("DEMO-JURISDICTION (illustrative, non-legal)");
        plant.setDesignCapacityM3d(45000.0);
        plant.setTimezone("UTC");
        plant.setDescription("Demonstration municipal wastewater treatment and water reclamation facility. "
                + "All seeded records are synthetic and must not be used for regulatory or design decisions.");
        return plants.save(plant);
    }

    private Map<String, TreatmentStage> seedStages(TreatmentPlant plant) {
        String[][] defs = {
                {"INLET", "Inlet & Screening", "INLET_SCREENING", "10.0", "Coarse and fine screening, grit removal and influent flow measurement."},
                {"PRIMARY", "Primary Treatment", "PRIMARY_TREATMENT", "35.0", "Primary sedimentation removes settleable solids and floating material."},
                {"BIO", "Biological Treatment", "BIOLOGICAL_TREATMENT", "75.0", "Anoxic and anaerobic selector zones for biological nutrient removal."},
                {"AERATION", "Aeration Basin", "AERATION", "90.0", "Fine-bubble aeration basins with dissolved oxygen control."},
                {"CLARIFIER", "Secondary Clarification", "SECONDARY_CLARIFICATION", "95.0", "Secondary clarifiers separate activated sludge from treated water."},
                {"FILTRATION", "Tertiary Filtration", "FILTRATION", "96.0", "Deep-bed filtration for residual suspended solids polishing."},
                {"DISINFECTION", "UV Disinfection", "DISINFECTION", "99.0", "Ultraviolet disinfection of final effluent."},
                {"SLUDGE", "Sludge Processing", "SLUDGE_PROCESSING", "60.0", "Thickening, dewatering and biosolids handling."}
        };
        Map<String, TreatmentStage> map = new LinkedHashMap<>();
        for (int i = 0; i < defs.length; i++) {
            TreatmentStage stage = new TreatmentStage();
            stage.setPlant(plant);
            stage.setCode(defs[i][0]);
            stage.setName(defs[i][1]);
            stage.setStageType(StageType.valueOf(defs[i][2]));
            stage.setSequenceNo(i + 1);
            stage.setTargetEfficiency(Double.parseDouble(defs[i][3]));
            stage.setDescription(defs[i][4]);
            map.put(stage.getCode(), stages.save(stage));
        }
        return map;
    }

    private Map<String, ProcessUnit> seedUnits(Map<String, TreatmentStage> stageMap) {
        Map<String, ProcessUnit> map = new LinkedHashMap<>();
        addUnit(map, stageMap.get("INLET"), "U-SCREEN", "Inlet Screening Unit", "SCREEN", 5200.0,
                "screen", -24, 0, 0, "{\"barSpacingMm\":6,\"gritClassifiers\":2}");
        addUnit(map, stageMap.get("PRIMARY"), "U-PRIMARY", "Primary Clarifier", "CLARIFIER", 3800.0,
                "clarifier", -16, 0, 0, "{\"diameterM\":24,\"scraperDrive\":\"central\"}");
        addUnit(map, stageMap.get("BIO"), "U-BIO", "Anoxic / Anaerobic Reactor", "REACTOR", 4200.0,
                "tank", -8, 0, 0, "{\"zones\":[\"anaerobic\",\"anoxic\",\"swing\"],\"mixers\":3}");
        addUnit(map, stageMap.get("AERATION"), "U-AER-01", "Aeration Basin A", "AERATION_TANK", 6000.0,
                "aeration", 0, 0, -4, "{\"fineBubbleDiffusers\":2400,\"DO_setpoint\":2.2}");
        addUnit(map, stageMap.get("AERATION"), "U-AER-02", "Aeration Basin B", "AERATION_TANK", 6000.0,
                "aeration", 0, 0, 4, "{\"fineBubbleDiffusers\":2400,\"DO_setpoint\":2.0}");
        addUnit(map, stageMap.get("CLARIFIER"), "U-CLAR-01", "Secondary Clarifier", "CLARIFIER", 4500.0,
                "clarifier", 8, 0, 0, "{\"diameterM\":32,\"RAS_ratio\":0.8}");
        addUnit(map, stageMap.get("FILTRATION"), "U-FILT", "Tertiary Filter Bank", "FILTER", 2500.0,
                "filter", 16, 0, 0, "{\"media\":\"dual_media\",\"units\":4}");
        addUnit(map, stageMap.get("DISINFECTION"), "U-UV", "UV Disinfection Channel", "DISINFECTION", 1800.0,
                "channel", 24, 0, 0, "{\"lamps\":96,\"dose_mj_cm2\":40}");
        addUnit(map, stageMap.get("SLUDGE"), "U-THICK", "Sludge Thickener", "THICKENER", 900.0,
                "clarifier", 8, 0, -16, "{\"type\":\"gravity_belt\",\"solidsCapture\":0.95}");
        addUnit(map, stageMap.get("SLUDGE"), "U-DEWATER", "Dewatering Press", "DEWATERING", 600.0,
                "press", 16, 0, -16, "{\"screwPresses\":2,\"cakeSolids\":22}");
        return map;
    }

    private void addUnit(Map<String, ProcessUnit> map, TreatmentStage stage, String code, String name,
                         String unitType, double capacity, String glb, double x, double y, double z, String metadata) {
        ProcessUnit unit = new ProcessUnit();
        unit.setStage(stage);
        unit.setCode(code);
        unit.setName(name);
        unit.setUnitType(unitType);
        unit.setCapacityM3(capacity);
        unit.setGlbModelKey(glb);
        unit.setLayoutX(x);
        unit.setLayoutY(y);
        unit.setLayoutZ(z);
        unit.setMetadataJson(metadata);
        unit.setStatus(UnitStatus.OPERATIONAL);
        map.put(code, units.save(unit));
    }

    private Map<String, Device> seedDevices(TreatmentPlant plant) {
        Map<String, Device> map = new LinkedHashMap<>();
        Device simulator = new Device();
        simulator.setPlant(plant);
        simulator.setDeviceKey("htk_simulator01");
        simulator.setName("SIM-01 Process Telemetry Simulator");
        simulator.setSecretHash(DeviceService.hashSecret("hts_hydro_sim_secret_2026"));
        simulator.setFirmware("hydro-sim-1.4.0");
        simulator.setStatus(DeviceStatus.OFFLINE);
        simulator.setRegisteredAt(Instant.now().minus(30, ChronoUnit.DAYS));
        map.put(simulator.getDeviceKey(), devices.save(simulator));

        Device analyser = new Device();
        analyser.setPlant(plant);
        analyser.setDeviceKey("htk_edge02");
        analyser.setName("EDGE-02 Online Analyser Gateway");
        analyser.setSecretHash(DeviceService.hashSecret("hts_edge02_secret_2026"));
        analyser.setFirmware("edge-gw-2.1.3");
        analyser.setStatus(DeviceStatus.OFFLINE);
        analyser.setRegisteredAt(Instant.now().minus(60, ChronoUnit.DAYS));
        map.put(analyser.getDeviceKey(), devices.save(analyser));

        deviceEvents.save(new DeviceEvent(simulator, "DEVICE_REGISTERED", Severity.LOW,
                "Simulator registered for demonstration telemetry", Instant.now().minus(30, ChronoUnit.DAYS)));
        deviceEvents.save(new DeviceEvent(analyser, "DEVICE_REGISTERED", Severity.LOW,
                "Online analyser gateway registered for demonstration telemetry", Instant.now().minus(60, ChronoUnit.DAYS)));
        return map;
    }

    private Map<String, Sensor> seedSensors(TreatmentPlant plant, Map<String, ProcessUnit> unitMap,
                                            Map<String, Device> deviceMap) {
        Map<String, Sensor> map = new LinkedHashMap<>();
        addSensor(map, plant, unitMap.get("U-SCREEN"), deviceMap.get("htk_edge02"), "SEN-PH-INLET",
                "Influent pH", MeasurementType.PH, "pH", 4.0, 11.0, "{\"method\":\"glass electrode\"}");
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-PH-EFF",
                "Final effluent pH", MeasurementType.PH, "pH", 4.0, 11.0, "{\"method\":\"glass electrode\"}");
        addSensor(map, plant, unitMap.get("U-AER-01"), deviceMap.get("htk_simulator01"), "SEN-TEMP-AER",
                "Aeration basin temperature", MeasurementType.TEMPERATURE, "degC", 5.0, 45.0, null);
        addSensor(map, plant, unitMap.get("U-AER-01"), deviceMap.get("htk_simulator01"), "SEN-DO-AER1",
                "Aeration Basin A dissolved oxygen", MeasurementType.DISSOLVED_OXYGEN, "mg/L", 0.0, 12.0, null);
        addSensor(map, plant, unitMap.get("U-AER-02"), deviceMap.get("htk_simulator01"), "SEN-DO-AER2",
                "Aeration Basin B dissolved oxygen", MeasurementType.DISSOLVED_OXYGEN, "mg/L", 0.0, 12.0, null);
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-TURB-EFF",
                "Final effluent turbidity", MeasurementType.TURBIDITY, "NTU", 0.0, 60.0, null);
        addSensor(map, plant, unitMap.get("U-SCREEN"), deviceMap.get("htk_edge02"), "SEN-COND-INLET",
                "Influent conductivity", MeasurementType.CONDUCTIVITY, "uS/cm", 0.0, 5000.0, null);
        addSensor(map, plant, unitMap.get("U-SCREEN"), deviceMap.get("htk_edge02"), "SEN-FLOW-IN",
                "Influent flow", MeasurementType.FLOW_RATE, "m3/h", 0.0, 5000.0, null);
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-FLOW-EFF",
                "Final effluent flow", MeasurementType.FLOW_RATE, "m3/h", 0.0, 5000.0, null);
        addSensor(map, plant, unitMap.get("U-SCREEN"), deviceMap.get("htk_edge02"), "SEN-COD-IN",
                "Influent COD (online estimate)", MeasurementType.COD, "mg/L", 0.0, 1200.0, null);
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-COD-EFF",
                "Final effluent COD (online estimate)", MeasurementType.COD, "mg/L", 0.0, 300.0, null);
        addSensor(map, plant, unitMap.get("U-SCREEN"), deviceMap.get("htk_edge02"), "SEN-BOD-IN",
                "Influent BOD5 (online estimate)", MeasurementType.BOD, "mg/L", 0.0, 600.0, null);
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-TSS-EFF",
                "Final effluent TSS", MeasurementType.TSS, "mg/L", 0.0, 120.0, null);
        addSensor(map, plant, unitMap.get("U-UV"), deviceMap.get("htk_edge02"), "SEN-NH4-EFF",
                "Final effluent ammonia-N", MeasurementType.AMMONIA_N, "mg/L", 0.0, 50.0, null);
        addSensor(map, plant, unitMap.get("U-AER-01"), deviceMap.get("htk_simulator01"), "SEN-ENERGY",
                "Plant energy meter", MeasurementType.ENERGY, "kWh", 0.0, 5000.0, "{\"scope\":\"aeration train\"}");
        return map;
    }

    private void addSensor(Map<String, Sensor> map, TreatmentPlant plant, ProcessUnit unit, Device device,
                           String tag, String name, MeasurementType type, String unitLabel, double min, double max,
                           String metadata) {
        Sensor sensor = new Sensor();
        sensor.setPlant(plant);
        sensor.setProcessUnit(unit);
        sensor.setDevice(device);
        sensor.setTag(tag);
        sensor.setName(name);
        sensor.setMeasurementType(type);
        sensor.setUnit(unitLabel);
        sensor.setMinValid(min);
        sensor.setMaxValid(max);
        sensor.setStatus(SensorStatus.ACTIVE);
        sensor.setCalibrationDueAt(LocalDate.now().plusMonths(4));
        sensor.setMetadataJson(metadata);
        map.put(tag, sensors.save(sensor));
    }

    private void seedEquipment(Map<String, ProcessUnit> unitMap) {
        addEquipment(unitMap.get("U-SCREEN"), "P-101", "Influent Pump 1", "CENTRIFUGAL_PUMP",
                "Grundfos", "NB80-200", 96 - random.nextInt(6), 18700, "RUNNING");
        addEquipment(unitMap.get("U-SCREEN"), "SCR-101", "Bar Screen Drive", "SCREEN_DRIVE",
                "Huber", "RoK4", 88 - random.nextInt(8), 12300, "RUNNING");
        addEquipment(unitMap.get("U-PRIMARY"), "CLR-201", "Primary Clarifier Scraper", "SCRAPER",
                "Ovivo", "CS-24", 76 - random.nextInt(6), 24100, "RUNNING");
        addEquipment(unitMap.get("U-AER-01"), "BLR-301", "Blower 1", "BLOWER",
                "Kaeser", "BS-55", 64 - random.nextInt(5), 31200, "RUNNING");
        addEquipment(unitMap.get("U-AER-02"), "BLR-302", "Blower 2", "BLOWER",
                "Kaeser", "BS-55", 91 - random.nextInt(4), 14800, "RUNNING");
        addEquipment(unitMap.get("U-AER-01"), "MIX-303", "Anoxic Mixer", "MIXER",
                "Flygt", "SR-4650", 82 - random.nextInt(6), 26400, "RUNNING");
        addEquipment(unitMap.get("U-AER-01"), "P-401", "RAS Pump", "CENTRIFUGAL_PUMP",
                "Sulzer", "XFP-100", 71 - random.nextInt(6), 21800, "RUNNING");
        addEquipment(unitMap.get("U-CLAR-01"), "CLR-501", "Secondary Clarifier Scraper", "SCRAPER",
                "Ovivo", "CS-32", 70 - random.nextInt(6), 28600, "RUNNING");
        addEquipment(unitMap.get("U-FILT"), "FLT-601", "Filter Backwash Pump", "PUMP",
                "Xylem", "NM-150", 55 - random.nextInt(8), 34100, "STANDBY");
        addEquipment(unitMap.get("U-UV"), "UV-701", "UV Lamp Bank 1", "UV_BANK",
                "Trojan", "UV3000", 84 - random.nextInt(5), 19100, "RUNNING");
        addEquipment(unitMap.get("U-THICK"), "THK-801", "Thickener Drive", "DRIVE",
                "Alfa Laval", "AS-900", 79 - random.nextInt(6), 22700, "RUNNING");
        addEquipment(unitMap.get("U-DEWATER"), "DSP-901", "Screw Press 1", "DEWATERING_PRESS",
                "Huber", "Q-Press", 48 - random.nextInt(6), 29800, "FAULT");
        addEquipment(unitMap.get("U-DEWATER"), "P-801", "Sludge Transfer Pump", "PROGRESSIVE_CAVITY_PUMP",
                "Seepex", "BN-35", 68 - random.nextInt(6), 30100, "MAINTENANCE");
    }

    private void addEquipment(ProcessUnit unit, String tag, String name, String type, String manufacturer,
                              String model, int condition, int runtime, String status) {
        Equipment eq = new Equipment();
        eq.setProcessUnit(unit);
        eq.setTag(tag);
        eq.setName(name);
        eq.setEquipmentType(type);
        eq.setManufacturer(manufacturer);
        eq.setModel(model);
        eq.setInstalledAt(LocalDate.now().minusDays(1200 + random.nextInt(2000)));
        eq.setConditionScore((double) Math.max(30, condition));
        eq.setRuntimeHours((double) runtime);
        eq.setStatus(EquipmentStatus.valueOf(status));
        eq.setLastMaintenanceAt(Instant.now().minus(random.nextInt(300) + 20, ChronoUnit.DAYS));
        eq.setMetadataJson("{\"criticality\":\"" + (type.contains("BLOWER") || type.contains("PRESS")
                ? "high" : "medium") + "\"}");
        equipmentRepo.save(eq);
    }

    private void seedReadings(Map<String, Sensor> sensorMap) {
        Instant end = Instant.now().truncatedTo(ChronoUnit.HOURS);
        Instant start = end.minus(30, ChronoUnit.DAYS);
        Map<String, Double> base = Map.ofEntries(
                Map.entry("SEN-PH-INLET", 7.25), Map.entry("SEN-PH-EFF", 7.05),
                Map.entry("SEN-TEMP-AER", 21.4), Map.entry("SEN-DO-AER1", 2.35),
                Map.entry("SEN-DO-AER2", 2.05), Map.entry("SEN-TURB-EFF", 6.2),
                Map.entry("SEN-COND-INLET", 1460.0), Map.entry("SEN-FLOW-IN", 1780.0),
                Map.entry("SEN-FLOW-EFF", 1685.0), Map.entry("SEN-COD-IN", 428.0),
                Map.entry("SEN-COD-EFF", 23.5), Map.entry("SEN-BOD-IN", 188.0),
                Map.entry("SEN-TSS-EFF", 11.8), Map.entry("SEN-NH4-EFF", 3.1),
                Map.entry("SEN-ENERGY", 1275.0)
        );
        Instant anomalyStart = end.minus(12, ChronoUnit.DAYS).minus(6, ChronoUnit.HOURS);
        Instant anomalyEnd = anomalyStart.plus(8, ChronoUnit.HOURS);
        int suspectSeed = 0;
        List<SensorReading> batch = new ArrayList<>();
        List<Sensor> allSensors = new ArrayList<>(sensorMap.values());
        for (Instant ts = start; !ts.isAfter(end); ts = ts.plus(1, ChronoUnit.HOURS)) {
            double diurnal = Math.sin((ts.toEpochMilli() / 3_600_000.0) * 2 * Math.PI / 24.0);
            boolean anomaly = !ts.isBefore(anomalyStart) && ts.isBefore(anomalyEnd);
            for (Sensor sensor : allSensors) {
                double value = valueFor(sensor.getTag(), base.get(sensor.getTag()), diurnal, anomaly);
                QualityFlag flag = QualityFlag.GOOD;
                if (suspectSeed < 3 && ts.equals(end.minus(5 + suspectSeed * 2L, ChronoUnit.HOURS))
                        && sensor.getTag().equals(switch (suspectSeed) {
                    case 0 -> "SEN-TURB-EFF";
                    case 1 -> "SEN-PH-EFF";
                    default -> "SEN-DO-AER2";
                })) {
                    value = suspectSeed == 0 ? 72.5 : suspectSeed == 1 ? 11.4 : -0.6;
                    flag = QualityFlag.SUSPECT;
                    suspectSeed++;
                }
                batch.add(new SensorReading(sensor, ts, round(value, 3), flag, "SEED", true));
            }
            if (batch.size() >= 1000) {
                readings.saveAll(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            readings.saveAll(batch);
        }
        log.info("Seeded {} synthetic sensor readings across {} sensors", readings.count(), allSensors.size());
    }

    private double valueFor(String tag, Double base, double diurnal, boolean anomaly) {
        if (base == null) {
            return 0;
        }
        double factor = switch (tag) {
            case "SEN-PH-INLET", "SEN-PH-EFF" -> 1 + 0.008 * diurnal;
            case "SEN-TEMP-AER" -> 1 + 0.04 * diurnal;
            case "SEN-DO-AER1", "SEN-DO-AER2" -> 1 - 0.08 * diurnal;
            case "SEN-FLOW-IN", "SEN-FLOW-EFF" -> 1 + 0.07 * diurnal;
            case "SEN-ENERGY" -> 1 + 0.05 * diurnal;
            case "SEN-COND-INLET" -> 1 + 0.03 * diurnal;
            default -> 1 + 0.02 * diurnal;
        };
        double noise = 1 + random.nextGaussian() * 0.018;
        double value = base * factor * noise;
        if (anomaly) {
            value *= switch (tag) {
                case "SEN-COD-IN", "SEN-BOD-IN" -> 1.65;
                case "SEN-COD-EFF" -> 2.55;
                case "SEN-TURB-EFF" -> 3.0;
                case "SEN-NH4-EFF" -> 1.9;
                case "SEN-DO-AER1", "SEN-DO-AER2" -> 0.72;
                case "SEN-ENERGY" -> 1.12;
                default -> 1.0;
            };
        }
        if (tag.equals("SEN-PH-INLET") || tag.equals("SEN-PH-EFF")) {
            return Math.max(4.2, Math.min(10.5, value));
        }
        return Math.max(0.01, value);
    }

    private void seedProcessRecords(TreatmentPlant plant, Map<String, TreatmentStage> stageMap) {
        Instant end = Instant.now().truncatedTo(ChronoUnit.HOURS);
        Instant start = end.minus(30, ChronoUnit.DAYS);
        Instant anomalyStart = end.minus(12, ChronoUnit.DAYS).minus(6, ChronoUnit.HOURS);
        Instant anomalyEnd = anomalyStart.plus(8, ChronoUnit.HOURS);
        List<TreatmentProcessRecord> batch = new ArrayList<>();
        for (Instant ts = start; !ts.isAfter(end); ts = ts.plus(1, ChronoUnit.HOURS)) {
            double diurnal = Math.sin((ts.toEpochMilli() / 3_600_000.0) * 2 * Math.PI / 24.0);
            boolean anomaly = !ts.isBefore(anomalyStart) && ts.isBefore(anomalyEnd);
            double codOut = (anomaly ? 58.0 : 23.5) + 2.5 * diurnal + random.nextGaussian() * 1.6;
            TreatmentProcessRecord r = new TreatmentProcessRecord();
            r.setPlant(plant);
            r.setRecordedAt(ts);
            r.setInfluentFlowM3h(round(1780 + 110 * diurnal + random.nextGaussian() * 35, 1));
            r.setEffluentFlowM3h(round(1685 + 100 * diurnal + random.nextGaussian() * 30, 1));
            r.setPh(round(7.15 + 0.08 * diurnal + random.nextGaussian() * 0.05, 2));
            r.setCodIn(round(428 + 25 * diurnal + random.nextGaussian() * 14, 1));
            r.setCodOut(round(Math.max(12, codOut), 1));
            r.setBodIn(round(188 + 12 * diurnal + random.nextGaussian() * 8, 1));
            r.setBodOut(round(Math.max(3, codOut * 0.35), 1));
            r.setTssIn(round(222 + 15 * diurnal + random.nextGaussian() * 9, 1));
            r.setTssOut(round(Math.max(4, codOut * 0.55), 1));
            r.setDissolvedOxygen(round(2.25 - 0.15 * diurnal + random.nextGaussian() * 0.08, 2));
            r.setEnergyKwh(round(1275 + 55 * diurnal + random.nextGaussian() * 40, 1));
            r.setChemicalDoseKg(round(18 + random.nextGaussian() * 1.5, 2));
            r.setNotes(anomaly ? "Synthetic wet-weather/load excursion scenario" : null);
            r.setSynthetic(true);
            batch.add(r);
            if (batch.size() >= 500) {
                processRecords.saveAll(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            processRecords.saveAll(batch);
        }

        String[] codPath = {"390", "305", "175", "92", "42", "30", "22"};
        List<TreatmentProcessRecord> stageBatch = new ArrayList<>();
        for (Instant ts = start; !ts.isAfter(end); ts = ts.plus(3, ChronoUnit.HOURS)) {
            boolean anomaly = !ts.isBefore(anomalyStart) && ts.isBefore(anomalyEnd);
            for (Map.Entry<String, TreatmentStage> entry : stageMap.entrySet()) {
                TreatmentStage stage = entry.getValue();
                TreatmentProcessRecord r = new TreatmentProcessRecord();
                r.setPlant(plant);
                r.setStage(stage);
                r.setRecordedAt(ts);
                r.setSynthetic(true);
                if (stage.getStageType() == StageType.SLUDGE_PROCESSING) {
                    r.setTssIn(round(7800 + random.nextGaussian() * 600, 1));
                    r.setTssOut(round(2100 + random.nextGaussian() * 220, 1));
                    r.setEnergyKwh(round(175 + random.nextGaussian() * 18, 1));
                    r.setNotes("Dewatering performance; COD/BOD not applicable to sludge stream");
                    stageBatch.add(r);
                    continue;
                }
                int idx = Math.min(stage.getSequenceNo() - 1, codPath.length - 1);
                double codOut = Double.parseDouble(codPath[idx]) * (anomaly ? (idx >= 4 ? 1.9 : 1.35) : 1.0)
                        + random.nextGaussian() * 2;
                double codIn = idx == 0 ? 428 : Double.parseDouble(codPath[idx - 1]);
                r.setInfluentFlowM3h(round(1780 + random.nextGaussian() * 40, 1));
                r.setEffluentFlowM3h(round(1690 + random.nextGaussian() * 36, 1));
                r.setPh(round(7.1 + random.nextGaussian() * 0.06, 2));
                r.setCodIn(round(codIn, 1));
                r.setCodOut(round(codOut, 1));
                r.setBodIn(round(codIn * 0.44, 1));
                r.setBodOut(round(codOut * 0.4, 1));
                r.setTssIn(round(codIn * 0.55, 1));
                r.setTssOut(round(codOut * 0.55, 1));
                if (stage.getStageType() == StageType.AERATION) {
                    r.setDissolvedOxygen(round(2.2 - (anomaly ? 0.6 : 0) + random.nextGaussian() * 0.1, 2));
                }
                r.setEnergyKwh(stage.getStageType() == StageType.AERATION
                        ? round(820 + random.nextGaussian() * 40, 1) : round(85 + random.nextGaussian() * 12, 1));
                stageBatch.add(r);
            }
            if (stageBatch.size() >= 400) {
                processRecords.saveAll(stageBatch);
                stageBatch.clear();
            }
        }
        if (!stageBatch.isEmpty()) {
            processRecords.saveAll(stageBatch);
        }
    }

    private void seedComplianceRules(TreatmentPlant plant) {
        addRule(plant, "PH", 6.5, 8.5, "pH", "DEMO-JURISDICTION (illustrative, non-legal)");
        addRule(plant, "COD", null, 125.0, "mg/L", "DEMO-JURISDICTION (illustrative, non-legal)");
        addRule(plant, "BOD", null, 25.0, "mg/L", "DEMO-JURISDICTION (illustrative, non-legal)");
        addRule(plant, "TSS", null, 35.0, "mg/L", "DEMO-JURISDICTION (illustrative, non-legal)");
        addRule(plant, "AMMONIA_N", null, 10.0, "mg/L", "DEMO-JURISDICTION (illustrative, non-legal)");
    }

    private void addRule(TreatmentPlant plant, String parameter, Double min, Double max, String unit,
                         String jurisdiction) {
        ComplianceRule rule = new ComplianceRule();
        rule.setPlant(plant);
        rule.setParameter(parameter);
        rule.setMinValue(min);
        rule.setMaxValue(max);
        rule.setUnit(unit);
        rule.setJurisdiction(jurisdiction);
        rule.setLegalSource("SYNTHETIC DEMONSTRATION THRESHOLD — not a legal standard. Replace with the site "
                + "permit limit and its competent-authority reference before operational use.");
        rule.setEffectiveFrom(LocalDate.now().minusYears(1));
        rule.setRuleVersion("demo-v1");
        rule.setNotes("Configured only to exercise compliance workflows. HYDROTREAT AI does not invent or certify legal limits.");
        rule.setActive(true);
        rules.save(rule);
    }

    private void seedSamplesAndResults(TreatmentPlant plant, Map<String, TreatmentStage> stageMap) {
        Instant end = Instant.now();
        List<WaterSample> sampleBatch = new ArrayList<>();
        for (int day = 30; day >= 0; day--) {
            Instant ts = end.minus(day, ChronoUnit.DAYS);
            WaterSample in = new WaterSample();
            in.setPlant(plant);
            in.setStage(stageMap.get("INLET"));
            in.setSampleCode("SMP-IN-" + ts.toString().substring(0, 10));
            in.setSampledAt(ts);
            in.setSampledBy("operator");
            in.setSamplingPoint("Influent channel after screening");
            in.setSampleType(SampleType.COMPOSITE);
            in.setNotes("Synthetic demonstration sample");
            sampleBatch.add(in);

            WaterSample eff = new WaterSample();
            eff.setPlant(plant);
            eff.setStage(stageMap.get("DISINFECTION"));
            eff.setSampleCode("SMP-EFF-" + ts.toString().substring(0, 10));
            eff.setSampledAt(ts);
            eff.setSampledBy("operator");
            eff.setSamplingPoint("Final effluent composite sampler");
            eff.setSampleType(SampleType.COMPOSITE);
            eff.setNotes("Synthetic demonstration sample");
            sampleBatch.add(eff);
        }
        samples.saveAll(sampleBatch);

        List<WaterQualityResult> resultBatch = new ArrayList<>();
        for (WaterSample sample : samples.findByPlantIdOrderBySampledAtDesc(plant.getId())) {
            boolean influent = sample.getSampleCode().startsWith("SMP-IN");
            long dayIndex = ChronoUnit.DAYS.between(sample.getSampledAt(), end);
            boolean exceedDay = !influent && (dayIndex % 9 == 0);
            if (influent) {
                addResult(resultBatch, sample, "PH", 7.15 + random.nextGaussian() * 0.12, "pH", 6.5, 8.5);
                addResult(resultBatch, sample, "COD", 420 + random.nextGaussian() * 35, "mg/L", null, 125.0);
                addResult(resultBatch, sample, "BOD", 185 + random.nextGaussian() * 18, "mg/L", null, 25.0);
                addResult(resultBatch, sample, "TSS", 218 + random.nextGaussian() * 20, "mg/L", null, 35.0);
                addResult(resultBatch, sample, "AMMONIA_N", 28 + random.nextGaussian() * 3, "mg/L", null, 10.0);
            } else {
                addResult(resultBatch, sample, "PH", 7.02 + random.nextGaussian() * 0.1, "pH", 6.5, 8.5);
                addResult(resultBatch, sample, "COD", (exceedDay ? 138 : 24) + random.nextGaussian() * 4, "mg/L", null, 125.0);
                addResult(resultBatch, sample, "BOD", (exceedDay ? 31 : 6.5) + random.nextGaussian() * 1.8, "mg/L", null, 25.0);
                addResult(resultBatch, sample, "TSS", (exceedDay ? 42 : 10.5) + random.nextGaussian() * 2.5, "mg/L", null, 35.0);
                addResult(resultBatch, sample, "AMMONIA_N", (exceedDay ? 12.4 : 2.9) + random.nextGaussian() * 0.6, "mg/L", null, 10.0);
            }
        }
        results.saveAll(resultBatch);
        log.info("Seeded {} samples and {} lab results", samples.count(), results.count());
    }

    private void addResult(List<WaterQualityResult> batch, WaterSample sample, String parameter, double value,
                           String unit, Double min, Double max) {
        WaterQualityResult r = new WaterQualityResult();
        r.setSample(sample);
        r.setParameter(parameter);
        r.setValue(round(value, 2));
        r.setUnit(unit);
        r.setMethod(parameter.equals("PH") ? "potentiometric" : "laboratory wet chemistry");
        r.setLaboratory("Demo Accredited Lab (synthetic)");
        r.setAnalyzedAt(sample.getSampledAt().plus(6, ChronoUnit.HOURS));
        r.setResultStatus(ResultStatus.FINAL);
        boolean exceeded = (min != null && value < min) || (max != null && value > max);
        r.setLimitStatus(exceeded ? LimitStatus.EXCEEDED : LimitStatus.WITHIN_LIMIT);
        r.setNotes("Synthetic laboratory result for demonstration; not real environmental data.");
        batch.add(r);
    }

    private void seedSludge(TreatmentPlant plant, Map<String, TreatmentStage> stageMap) {
        TreatmentStage sludgeStage = stageMap.get("SLUDGE");
        Instant end = Instant.now();
        List<SludgeRecord> batch = new ArrayList<>();
        for (int day = 30; day >= 0; day--) {
            Instant ts = end.minus(day, ChronoUnit.DAYS);
            SludgeRecord production = new SludgeRecord();
            production.setPlant(plant);
            production.setStage(sludgeStage);
            production.setRecordType(SludgeRecordType.PRODUCTION);
            production.setQuantityKg(round(1850 + random.nextGaussian() * 180, 1));
            production.setDrySolidsPct(round(4.1 + random.nextGaussian() * 0.25, 2));
            production.setQualityParam("VS/TS ratio 0.68 (synthetic)");
            production.setRecordedAt(ts);
            production.setNotes("Synthetic daily waste activated sludge production");
            batch.add(production);

            if (day % 7 == 0) {
                SludgeRecord transport = new SludgeRecord();
                transport.setPlant(plant);
                transport.setStage(sludgeStage);
                transport.setRecordType(SludgeRecordType.TRANSPORT);
                transport.setQuantityKg(round(4200 + random.nextGaussian() * 250, 1));
                transport.setDrySolidsPct(round(22.5 + random.nextGaussian() * 1.2, 2));
                transport.setDestination("Regional biosolids management facility (demo)");
                transport.setContractor("GreenCycle Environmental (demo)");
                transport.setTransportRef("TRK-" + (1000 + day));
                transport.setRecordedAt(ts);
                transport.setNotes("Synthetic transport record");
                batch.add(transport);

                SludgeRecord disposal = new SludgeRecord();
                disposal.setPlant(plant);
                disposal.setStage(sludgeStage);
                disposal.setRecordType(SludgeRecordType.DISPOSAL);
                disposal.setQuantityKg(round(4100 + random.nextGaussian() * 240, 1));
                disposal.setDrySolidsPct(round(22.0 + random.nextGaussian() * 1.1, 2));
                disposal.setDestination("Land application site B (demo)");
                disposal.setContractor("GreenCycle Environmental (demo)");
                disposal.setRecordedAt(ts);
                disposal.setNotes("Synthetic disposal record");
                batch.add(disposal);
            }
        }
        sludge.saveAll(batch);
    }

    private void seedMaintenance() {
        Map<String, Equipment> byTag = new HashMap<>();
        equipmentRepo.findAll().forEach(e -> byTag.put(e.getTag(), e));
        createOrder(byTag.get("BLR-301"), "Blower 1 vibration trend review", "Inspect bearings and coupling alignment after rising vibration trend.",
                Priority.HIGH, MaintenanceStatus.IN_PROGRESS, Instant.now().minus(2, ChronoUnit.DAYS), null, null,
                "Meera Nair", null, null);
        createOrder(byTag.get("DSP-901"), "Screw press 1 fault — throughput loss", "Press tripped on overload. Dewatering capacity reduced.",
                Priority.CRITICAL, MaintenanceStatus.OPEN, Instant.now().minus(8, ChronoUnit.HOURS), null, null,
                "Daniel Okafor", null, null);
        createOrder(byTag.get("FLT-601"), "Filter backwash pump seal inspection", "Plan seal replacement during next low-flow window.",
                Priority.MEDIUM, MaintenanceStatus.SCHEDULED, Instant.now().minus(4, ChronoUnit.DAYS),
                Instant.now().plus(3, ChronoUnit.DAYS), null, "Meera Nair", null, null);
        MaintenanceOrder completed = createOrder(byTag.get("P-101"), "Influent pump 1 mechanical seal replacement",
                "Seal replaced and pump returned to service.", Priority.HIGH, MaintenanceStatus.COMPLETED,
                Instant.now().minus(18, ChronoUnit.DAYS), Instant.now().minus(17, ChronoUnit.DAYS),
                Instant.now().minus(16, ChronoUnit.DAYS), "Maintenance Crew A", 95, null);
        createOrder(byTag.get("SCR-101"), "Screen drive chain lubrication", "Routine chain lubrication and wear inspection.",
                Priority.LOW, MaintenanceStatus.COMPLETED, Instant.now().minus(25, ChronoUnit.DAYS),
                Instant.now().minus(24, ChronoUnit.DAYS), Instant.now().minus(24, ChronoUnit.DAYS),
                "Maintenance Crew B", 30, null);
        createOrder(byTag.get("UV-701"), "UV lamp bank performance check", "Validate lamp intensity after 8,000 hours.",
                Priority.MEDIUM, MaintenanceStatus.OPEN, Instant.now().minus(6, ChronoUnit.DAYS), null, null,
                "Meera Nair", null, null);
        createOrder(byTag.get("P-801"), "Sludge pump rotor inspection", "Progressive cavity pump performance degradation.",
                Priority.HIGH, MaintenanceStatus.IN_PROGRESS, Instant.now().minus(1, ChronoUnit.DAYS), null, null,
                "Maintenance Crew A", null, null);
    }

    private MaintenanceOrder createOrder(Equipment eq, String title, String description, Priority priority,
                                         MaintenanceStatus status, Instant reported, Instant scheduled,
                                         Instant completed, String assignedTo, Integer downtime, String notes) {
        MaintenanceOrder order = new MaintenanceOrder();
        order.setEquipment(eq);
        order.setCode("WO-DEMO-" + String.format("%03d", workOrders.count() + 1));
        order.setTitle(title);
        order.setDescription(description);
        order.setPriority(priority);
        order.setStatus(status);
        order.setReportedAt(reported);
        order.setScheduledAt(scheduled);
        order.setCompletedAt(completed);
        order.setAssignedTo(assignedTo);
        order.setDowntimeMinutes(downtime);
        order.setCreatedBy("system-seed");
        order.setNotes(notes);
        order.setFailureRiskAtCreation(0.4 + random.nextDouble() * 0.4);
        return workOrders.save(order);
    }

    private void seedIncidents(TreatmentPlant plant) {
        addIncident(plant, "TREATMENT_EXCURSION", Severity.HIGH, Instant.now().minus(12, ChronoUnit.DAYS),
                "Synthetic scenario: elevated effluent COD and turbidity during a high-load event. "
                        + "Demo record only; not a real environmental incident.",
                IncidentStatus.RESOLVED, "Aeration setpoint adjusted by operator and load returned to normal.",
                true);
        addIncident(plant, "EQUIPMENT_RELEASE", Severity.MEDIUM, Instant.now().minus(3, ChronoUnit.DAYS),
                "Synthetic scenario: minor polymer spill contained within bunded area.",
                IncidentStatus.INVESTIGATING, null, false);
        addIncident(plant, "ODOUR_COMPLAINT", Severity.LOW, Instant.now().minus(20, ChronoUnit.DAYS),
                "Synthetic scenario: odour complaint logged from neighbouring facility.",
                IncidentStatus.CLOSED, "Odour control dosing checked; no further complaints.", true);
    }

    private void addIncident(TreatmentPlant plant, String type, Severity severity, Instant occurred,
                             String description, IncidentStatus status, String corrective, boolean closed) {
        EnvironmentalIncident incident = new EnvironmentalIncident();
        incident.setPlant(plant);
        incident.setCode("INC-DEMO-" + String.format("%03d", incidents.count() + 1));
        incident.setIncidentType(type);
        incident.setSeverity(severity);
        incident.setOccurredAt(occurred);
        incident.setReportedAt(occurred.plus(2, ChronoUnit.HOURS));
        incident.setDescription(description);
        incident.setStatus(status);
        incident.setCorrectiveAction(corrective);
        incident.setReportedBy("operator");
        incident.setClosedAt(closed ? occurred.plus(1, ChronoUnit.DAYS) : null);
        incidents.save(incident);
    }

    private void seedAlerts(TreatmentPlant plant) {
        alerts.save(new Alert(plant, "TREATMENT_EFFICIENCY_LOW", Severity.HIGH,
                "Synthetic scenario: COD removal efficiency dipped below target during the seeded high-load event.",
                "PROCESS", "RWP-01"));
        alerts.save(new Alert(plant, "LAB_EXCEEDANCE", Severity.HIGH,
                "Synthetic lab demo result exceeded a configured demonstration threshold (not a legal determination).",
                "COMPLIANCE_RULE", "BOD"));
        alerts.save(new Alert(plant, "MAINTENANCE_PRIORITY", Severity.CRITICAL,
                "Dewatering press DSP-901 is faulted with a critical work order open.",
                "EQUIPMENT", "DSP-901"));
        alerts.save(new Alert(plant, "DEVICE_OFFLINE", Severity.MEDIUM,
                "SIM-01 simulator is registered but no live telemetry has been received yet.",
                "DEVICE", "htk_simulator01"));
    }

    private double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
