package com.hydrotreat.ai.domain;

import com.hydrotreat.ai.domain.DomainEnums.PredictionType;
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
@Table(name = "process_prediction")
@Getter
@Setter
public class ProcessPrediction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private TreatmentPlant plant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stage_id")
    private TreatmentStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "prediction_type", nullable = false, length = 40)
    private PredictionType predictionType;

    @Column(name = "model_name", nullable = false, length = 120)
    private String modelName;

    @Column(name = "model_version", nullable = false, length = 60)
    private String modelVersion;

    @Column(name = "target_parameter", length = 60)
    private String targetParameter;

    @Column(name = "predicted_value")
    private Double predictedValue;

    @Column(length = 30)
    private String unit;

    private Double confidence;

    @Column(name = "horizon_minutes")
    private Integer horizonMinutes;

    @Column(name = "features_json", columnDefinition = "text")
    private String featuresJson;

    @Column(name = "explanation_json", columnDefinition = "text")
    private String explanationJson;

    @Column(nullable = false)
    private boolean synthetic = true;

    @Column(nullable = false)
    private boolean reviewed = false;

    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    public ProcessPrediction() {
    }
}
