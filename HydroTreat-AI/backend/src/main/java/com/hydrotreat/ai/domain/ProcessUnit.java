package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.UnitStatus;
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
@Table(name = "process_unit")
@Getter
@Setter
public class ProcessUnit extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private TreatmentStage stage;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "unit_type", nullable = false, length = 60)
    private String unitType;

    @Column(name = "model_ref", length = 120)
    private String modelRef;

    @Column(name = "glb_model_key", length = 80)
    private String glbModelKey = "tank";

    @Column(name = "capacity_m3")
    private Double capacityM3;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UnitStatus status = UnitStatus.OPERATIONAL;

    @Column(name = "layout_x", nullable = false)
    private Double layoutX = 0.0;

    @Column(name = "layout_y", nullable = false)
    private Double layoutY = 0.0;

    @Column(name = "layout_z", nullable = false)
    private Double layoutZ = 0.0;

    @Column(name = "metadata_json", columnDefinition = "text")
    private String metadataJson;
}
