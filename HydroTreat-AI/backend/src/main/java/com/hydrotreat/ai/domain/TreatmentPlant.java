package com.hydrotreat.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "treatment_plant")
@Getter
@Setter
public class TreatmentPlant extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 200)
    private String location;

    @Column(length = 80)
    private String jurisdiction;

    @Column(name = "design_capacity_m3d")
    private Double designCapacityM3d;

    @Column(nullable = false, length = 64)
    private String timezone = "UTC";

    @Column(columnDefinition = "text")
    private String description;
}
