package com.hydrotreat.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "compliance_rule")
@Getter
@Setter
public class ComplianceRule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plant_id")
    private TreatmentPlant plant;

    @Column(nullable = false, length = 60)
    private String parameter;

    @Column(name = "min_value")
    private Double minValue;

    @Column(name = "max_value")
    private Double maxValue;

    @Column(nullable = false, length = 30)
    private String unit;

    @Column(nullable = false, length = 120)
    private String jurisdiction;

    @Column(name = "legal_source", nullable = false, length = 400)
    private String legalSource;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "rule_version", nullable = false, length = 40)
    private String ruleVersion;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(nullable = false)
    private boolean active = true;
}
