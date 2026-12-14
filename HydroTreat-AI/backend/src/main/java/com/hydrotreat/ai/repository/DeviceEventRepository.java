package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.DeviceEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeviceEventRepository extends JpaRepository<DeviceEvent, Long> {
    List<DeviceEvent> findTop100ByOrderByOccurredAtDesc();

    List<DeviceEvent> findByDeviceIdOrderByOccurredAtDesc(Long deviceId);

    List<DeviceEvent> findTop100ByDevicePlantIdOrderByOccurredAtDesc(Long plantId);

    List<DeviceEvent> findTop100ByAcknowledgedFalseOrderByOccurredAtDesc();
}
