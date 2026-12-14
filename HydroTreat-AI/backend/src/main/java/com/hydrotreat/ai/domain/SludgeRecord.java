package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.SludgeRecordType;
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
@Table(name = "sludge_record")
@Getter
@Setter
public class SludgeRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stage_id")
    private TreatmentStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "record_type", nullable = false, length = 30)
    private SludgeRecordType recordType;

    @Column(name = "quantity_kg", nullable = false)
    private Double quantityKg;

    @Column(name = "dry_solids_pct")
    private Double drySolidsPct;

    @Column(name = "quality_param", length = 120)
    private String qualityParam;

    @Column(length = 200)
    private String destination;

    @Column(length = 160)
    private String contractor;

    @Column(name = "transport_ref", length = 80)
    private String transportRef;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(columnDefinition = "text")
    private String notes;
}
