package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.EquipmentStatus;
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
import java.time.LocalDate;

@Entity
@Table(name = "equipment")
@Getter
@Setter
public class Equipment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "process_unit_id", nullable = false)
    private ProcessUnit processUnit;

    @Column(nullable = false, unique = true, length = 60)
    private String tag;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "equipment_type", nullable = false, length = 60)
    private String equipmentType;

    @Column(length = 120)
    private String manufacturer;

    @Column(length = 120)
    private String model;

    @Column(name = "installed_at")
    private LocalDate installedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EquipmentStatus status = EquipmentStatus.RUNNING;

    @Column(name = "condition_score", nullable = false)
    private Double conditionScore = 100.0;

    @Column(name = "runtime_hours", nullable = false)
    private Double runtimeHours = 0.0;

    @Column(name = "last_maintenance_at")
    private Instant lastMaintenanceAt;

    @Column(name = "metadata_json", columnDefinition = "text")
    private String metadataJson;
}
