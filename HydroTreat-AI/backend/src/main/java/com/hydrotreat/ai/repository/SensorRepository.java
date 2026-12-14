package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SensorRepository extends JpaRepository<Sensor, Long> {
    Optional<Sensor> findByTag(String tag);

    List<Sensor> findByPlantIdOrderByTagAsc(Long plantId);

    List<Sensor> findByDeviceIdOrderByTagAsc(Long deviceId);

    List<Sensor> findByProcessUnitIdOrderByTagAsc(Long processUnitId);

    long countByDeviceId(Long deviceId);
}
