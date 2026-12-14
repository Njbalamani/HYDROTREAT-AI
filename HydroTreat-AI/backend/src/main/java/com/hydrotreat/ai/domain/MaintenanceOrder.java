package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus;
import com.hydrotreat.ai.domain.DomainEnums.Priority;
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
@Table(name = "maintenance_order")
@Getter
@Setter
public class MaintenanceOrder extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MaintenanceStatus status = MaintenanceStatus.OPEN;

    @Column(name = "reported_at", nullable = false)
    private Instant reportedAt;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "assigned_to", length = 120)
    private String assignedTo;

    @Column(name = "downtime_minutes")
    private Integer downtimeMinutes;

    @Column(name = "failure_risk_at_creation")
    private Double failureRiskAtCreation;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(columnDefinition = "text")
    private String notes;
}
