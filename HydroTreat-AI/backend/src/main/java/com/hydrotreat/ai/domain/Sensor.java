package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.MeasurementType;
import com.hydrotreat.ai.domain.DomainEnums.SensorStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "sensor")
@Getter
@Setter
public class Sensor extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "process_unit_id")
    private ProcessUnit processUnit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;

    @Column(nullable = false, unique = true, length = 80)
    private String tag;

    @Column(nullable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "measurement_type", nullable = false, length = 50)
    private MeasurementType measurementType;

    @Column(nullable = false, length = 30)
    private String unit;

    @Column(name = "min_valid")
    private Double minValid;

    @Column(name = "max_valid")
    private Double maxValid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SensorStatus status = SensorStatus.ACTIVE;

    @Column(name = "calibration_due_at")
    private LocalDate calibrationDueAt;

    @Column(name = "metadata_json", columnDefinition = "text")
    private String metadataJson;
}
