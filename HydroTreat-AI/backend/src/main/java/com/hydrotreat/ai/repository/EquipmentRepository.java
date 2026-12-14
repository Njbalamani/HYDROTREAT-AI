package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    Optional<Equipment> findByTag(String tag);

    List<Equipment> findByProcessUnitStagePlantIdOrderByTagAsc(Long plantId);

    List<Equipment> findByProcessUnitIdOrderByTagAsc(Long processUnitId);

    @Query("select e from Equipment e join fetch e.processUnit u join fetch u.stage s join fetch s.plant where e.id = :id")
    Optional<Equipment> findDetailedById(@Param("id") Long id);

    long countByStatus(com.hydrotreat.ai.domain.DomainEnums.EquipmentStatus status);
}
