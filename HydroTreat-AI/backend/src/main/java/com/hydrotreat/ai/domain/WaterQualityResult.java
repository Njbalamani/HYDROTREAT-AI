package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.LimitStatus;
import com.hydrotreat.ai.domain.DomainEnums.ResultStatus;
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
@Table(name = "water_quality_result")
@Getter
@Setter
public class WaterQualityResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sample_id", nullable = false)
    private WaterSample sample;

    @Column(nullable = false, length = 60)
    private String parameter;

    @Column(name = "value", nullable = false)
    private Double value;

    @Column(nullable = false, length = 30)
    private String unit;

    @Column(length = 120)
    private String method;

    @Column(length = 160)
    private String laboratory;

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 30)
    private ResultStatus resultStatus = ResultStatus.PRELIMINARY;

    @Enumerated(EnumType.STRING)
    @Column(name = "limit_status", nullable = false, length = 30)
    private LimitStatus limitStatus = LimitStatus.UNKNOWN;

    @Column(columnDefinition = "text")
    private String notes;
}
