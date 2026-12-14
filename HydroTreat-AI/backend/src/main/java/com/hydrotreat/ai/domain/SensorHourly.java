package com.hydrotreat.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "sensor_hourly")
@Getter
@Setter
public class SensorHourly {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sensor_id", nullable = false)
    private Sensor sensor;

    @Column(name = "bucket_start", nullable = false)
    private Instant bucketStart;

    @Column(name = "avg_value", nullable = false)
    private Double avgValue;

    @Column(name = "min_value", nullable = false)
    private Double minValue;

    @Column(name = "max_value", nullable = false)
    private Double maxValue;

    @Column(name = "stddev_value")
    private Double stddevValue;

    @Column(name = "sample_count", nullable = false)
    private Integer sampleCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public SensorHourly() {
    }

    public SensorHourly(Sensor sensor, Instant bucketStart, Double avgValue, Double minValue,
                        Double maxValue, Double stddevValue, Integer sampleCount) {
        this.sensor = sensor;
        this.bucketStart = bucketStart;
        this.avgValue = avgValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.stddevValue = stddevValue;
        this.sampleCount = sampleCount;
    }
}
