package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.TreatmentPlant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TreatmentPlantRepository extends JpaRepository<TreatmentPlant, Long> {
    Optional<TreatmentPlant> findByCode(String code);

    List<TreatmentPlant> findAllByOrderByNameAsc();
}
