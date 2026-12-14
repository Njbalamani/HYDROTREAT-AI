package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.SampleType;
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

import java.time.Instant;

@Entity
@Table(name = "water_sample")
@Getter
@Setter
public class WaterSample extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stage_id")
    private TreatmentStage stage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sensor_id")
    private Sensor sensor;

    @Column(name = "sample_code", nullable = false, unique = true, length = 60)
    private String sampleCode;

    @Column(name = "sampled_at", nullable = false)
    private Instant sampledAt;

    @Column(name = "sampled_by", length = 120)
    private String sampledBy;

    @Column(name = "sampling_point", nullable = false, length = 160)
    private String samplingPoint;

    @Enumerated(EnumType.STRING)
    @Column(name = "sample_type", nullable = false, length = 40)
    private SampleType sampleType = SampleType.GRAB;

    @Column(columnDefinition = "text")
    private String notes;
}
