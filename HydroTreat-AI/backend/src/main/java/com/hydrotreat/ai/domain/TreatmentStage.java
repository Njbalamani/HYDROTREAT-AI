package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.StageType;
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

@Entity
@Table(name = "treatment_stage")
@Getter
@Setter
public class TreatmentStage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage_type", nullable = false, length = 40)
    private StageType stageType;

    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "target_efficiency")
    private Double targetEfficiency;
}
