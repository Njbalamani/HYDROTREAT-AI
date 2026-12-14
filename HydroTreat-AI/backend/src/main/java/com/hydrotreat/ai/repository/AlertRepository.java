package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findTop100ByOrderByCreatedAtDesc();

    List<Alert> findByPlantIdOrderByCreatedAtDesc(Long plantId);

    List<Alert> findTop100ByAcknowledgedFalseOrderByCreatedAtDesc();

    long countByAcknowledgedFalse();
}
