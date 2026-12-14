package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus;
import com.hydrotreat.ai.domain.MaintenanceOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MaintenanceOrderRepository extends JpaRepository<MaintenanceOrder, Long> {
    List<MaintenanceOrder> findByEquipmentIdOrderByReportedAtDesc(Long equipmentId);

    List<MaintenanceOrder> findByStatusOrderByReportedAtDesc(MaintenanceStatus status);

    List<MaintenanceOrder> findAllByOrderByReportedAtDesc();

    List<MaintenanceOrder> findByEquipmentProcessUnitStagePlantIdOrderByReportedAtDesc(Long plantId);

    long countByStatus(MaintenanceStatus status);

    long countByEquipmentIdAndStatusIn(Long equipmentId, Collection<MaintenanceStatus> statuses);
}
