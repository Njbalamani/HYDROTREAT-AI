package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.QualityFlag;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "sensor_reading")
@Getter
@Setter
public class SensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sensor_id", nullable = false)
    private Sensor sensor;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "value", nullable = false)
    private Double value;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_flag", nullable = false, length = 20)
    private QualityFlag qualityFlag = QualityFlag.GOOD;

    @Column(nullable = false, length = 30)
    private String source = "API";

    @Column(nullable = false)
    private boolean synthetic = false;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    public SensorReading() {
    }

    public SensorReading(Sensor sensor, Instant recordedAt, Double value, QualityFlag qualityFlag,
                         String source, boolean synthetic) {
        this.sensor = sensor;
        this.recordedAt = recordedAt;
        this.value = value;
        this.qualityFlag = qualityFlag;
        this.source = source;
        this.synthetic = synthetic;
        this.receivedAt = Instant.now();
    }
}
