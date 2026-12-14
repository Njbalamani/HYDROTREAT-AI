package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.DeviceStatus;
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
@Table(name = "device")
@Getter
@Setter
public class Device extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @Column(name = "device_key", nullable = false, unique = true, length = 80)
    private String deviceKey;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "secret_hash", nullable = false, length = 128)
    private String secretHash;

    @Column(length = 60)
    private String firmware;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeviceStatus status = DeviceStatus.OFFLINE;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt = Instant.now();
}
