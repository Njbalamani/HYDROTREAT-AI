package com.hydrotreat.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "treatment_process_record")
@Getter
@Setter
public class TreatmentProcessRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stage_id")
    private TreatmentStage stage;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "influent_flow_m3h")
    private Double influentFlowM3h;

    @Column(name = "effluent_flow_m3h")
    private Double effluentFlowM3h;

    private Double ph;

    @Column(name = "cod_in")
    private Double codIn;

    @Column(name = "cod_out")
    private Double codOut;

    @Column(name = "bod_in")
    private Double bodIn;

    @Column(name = "bod_out")
    private Double bodOut;

    @Column(name = "tss_in")
    private Double tssIn;

    @Column(name = "tss_out")
    private Double tssOut;

    @Column(name = "dissolved_oxygen")
    private Double dissolvedOxygen;

    @Column(name = "energy_kwh")
    private Double energyKwh;

    @Column(name = "chemical_dose_kg")
    private Double chemicalDoseKg;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(nullable = false)
    private boolean synthetic = true;
}
