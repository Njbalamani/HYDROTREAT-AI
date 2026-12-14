package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<AuditLog> findByActorContainingIgnoreCaseOrderByCreatedAtDesc(String actor, Pageable pageable);
}
