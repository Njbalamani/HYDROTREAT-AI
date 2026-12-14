package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.EnvironmentalIncident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnvironmentalIncidentRepository extends JpaRepository<EnvironmentalIncident, Long> {
    Optional<EnvironmentalIncident> findByCode(String code);

    List<EnvironmentalIncident> findByPlantIdOrderByOccurredAtDesc(Long plantId);
}
