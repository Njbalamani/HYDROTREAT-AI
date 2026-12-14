package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.domain.DomainEnums.DeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findByDeviceKey(String deviceKey);

    List<Device> findByPlantIdOrderByNameAsc(Long plantId);

    List<Device> findByStatus(DeviceStatus status);

    long countByStatus(DeviceStatus status);
}
