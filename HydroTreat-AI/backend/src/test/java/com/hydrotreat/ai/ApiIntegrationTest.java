package com.hydrotreat.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.Alert;
import com.hydrotreat.ai.domain.AppUser;
import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.domain.DomainEnums.MeasurementType;
import com.hydrotreat.ai.domain.DomainEnums.QualityFlag;
import com.hydrotreat.ai.domain.DomainEnums.Role;
import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.SensorReading;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.repository.AlertRepository;
import com.hydrotreat.ai.repository.AppUserRepository;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.service.IngestionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private TreatmentPlantRepository plants;
    @Autowired
    private DeviceRepository devices;
    @Autowired
    private SensorRepository sensors;
    @Autowired
    private AlertRepository alerts;
    @Autowired
    private IngestionService ingestionService;

    @Test
    void loginIssuesTokenAndProtectedEndpointRequiresAuthentication() throws Exception {
        String username = "viewer-" + UUID.randomUUID();
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setDisplayName("Test Viewer");
        user.setPasswordHash(passwordEncoder.encode("TestPass!2026"));
        user.setRole(Role.VIEWER);
        user.setEnabled(true);
        users.save(user);

        mockMvc.perform(get("/api/plants")).andExpect(status().isUnauthorized());

        String loginBody = objectMapper.writeValueAsString(
                java.util.Map.of("username", username, "password", "TestPass!2026"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("VIEWER"))
                .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        String token = json.get("token").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value("VIEWER"));
    }

    @Test
    void badCredentialsAreRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"missing-user\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ingestionMarksOutOfRangeReadingAndRaisesOneAlert() {
        TreatmentPlant plant = plant();
        Device device = device(plant);
        Sensor sensor = sensor(plant, device, 6.5, 8.5);

        SensorReading first = ingestionService.ingest(device, sensor.getTag(), Instant.now(),
                11.2, null, false, "API");
        SensorReading second = ingestionService.ingest(device, sensor.getTag(), Instant.now().minusSeconds(60),
                11.5, null, false, "API");

        assertThat(first.getQualityFlag()).isEqualTo(QualityFlag.SUSPECT);
        assertThat(second.getQualityFlag()).isEqualTo(QualityFlag.SUSPECT);

        List<Alert> plantAlerts = alerts.findByPlantIdOrderByCreatedAtDesc(plant.getId());
        assertThat(plantAlerts).hasSize(1);
        assertThat(plantAlerts.get(0).getAlertType()).isEqualTo("SENSOR_RANGE_EXCEEDED");
    }

    @Test
    void ingestionRejectsDuplicateTimestamp() {
        TreatmentPlant plant = plant();
        Device device = device(plant);
        Sensor sensor = sensor(plant, device, 6.5, 8.5);
        Instant ts = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS).minusSeconds(30);

        ingestionService.ingest(device, sensor.getTag(), ts, 7.1, null, false, "API");

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> ingestionService.ingest(device, sensor.getTag(), ts, 7.2, null, false, "API"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate reading");
    }

    private TreatmentPlant plant() {
        TreatmentPlant plant = new TreatmentPlant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        plant.setCode("TEST-" + suffix);
        plant.setName("Test Plant " + suffix);
        plant.setLocation("Test");
        plant.setJurisdiction("TEST");
        plant.setDesignCapacityM3d(10000.0);
        return plants.save(plant);
    }

    private Device device(TreatmentPlant plant) {
        Device device = new Device();
        device.setPlant(plant);
        device.setDeviceKey("htk_test_" + UUID.randomUUID());
        device.setName("Test Device");
        device.setSecretHash("test-hash");
        return devices.save(device);
    }

    private Sensor sensor(TreatmentPlant plant, Device device, double min, double max) {
        Sensor sensor = new Sensor();
        sensor.setPlant(plant);
        sensor.setDevice(device);
        sensor.setTag("SEN-TEST-" + UUID.randomUUID());
        sensor.setName("Test pH sensor");
        sensor.setMeasurementType(MeasurementType.PH);
        sensor.setUnit("pH");
        sensor.setMinValid(min);
        sensor.setMaxValid(max);
        return sensors.save(sensor);
    }
}
