package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.DomainEnums.EquipmentStatus;
import com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus;
import com.hydrotreat.ai.domain.DomainEnums.Priority;
import com.hydrotreat.ai.domain.Equipment;
import com.hydrotreat.ai.domain.MaintenanceOrder;
import com.hydrotreat.ai.repository.EquipmentRepository;
import com.hydrotreat.ai.repository.MaintenanceOrderRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

@Service
public class MaintenanceService {

    private static final Set<MaintenanceStatus> ACTIVE_STATUSES = EnumSet.of(
            MaintenanceStatus.OPEN, MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS);

    private final EquipmentRepository equipment;
    private final MaintenanceOrderRepository orders;

    public MaintenanceService(EquipmentRepository equipment, MaintenanceOrderRepository orders) {
        this.equipment = equipment;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.EquipmentDto> equipmentForPlant(Long plantId) {
        return equipment.findByProcessUnitStagePlantIdOrderByTagAsc(plantId).stream()
                .map(eq -> {
                    long open = orders.countByEquipmentIdAndStatusIn(eq.getId(), ACTIVE_STATUSES);
                    return new ApiDtos.EquipmentDto(eq.getId(), eq.getTag(), eq.getName(), eq.getEquipmentType(),
                            eq.getManufacturer(), eq.getModel(), eq.getStatus(), eq.getConditionScore(),
                            eq.getRuntimeHours(), eq.getLastMaintenanceAt(),
                            FailureRiskCalculator.estimate(eq, open), eq.getProcessUnit().getId(),
                            eq.getProcessUnit().getCode(),
                            eq.getProcessUnit().getStage().getCode(), open);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.MaintenanceDto> ordersForPlant(Long plantId) {
        return orders.findByEquipmentProcessUnitStagePlantIdOrderByReportedAtDesc(plantId).stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public ApiDtos.MaintenanceDto create(Long equipmentId, ApiDtos.MaintenanceRequest request, String actor) {
        Equipment eq = equipment.findById(equipmentId)
                .orElseThrow(() -> new NoSuchElementException("Equipment not found: " + equipmentId));
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("Work order title is required");
        }
        long open = orders.countByEquipmentIdAndStatusIn(equipmentId, ACTIVE_STATUSES);
        MaintenanceOrder order = new MaintenanceOrder();
        order.setEquipment(eq);
        order.setCode("WO-" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID().toString().substring(0, 4));
        order.setTitle(request.title());
        order.setDescription(request.description());
        order.setPriority(request.priority() == null ? Priority.MEDIUM
                : Priority.valueOf(request.priority().toUpperCase()));
        order.setStatus(request.scheduledAt() == null ? MaintenanceStatus.OPEN : MaintenanceStatus.SCHEDULED);
        order.setReportedAt(Instant.now());
        order.setScheduledAt(request.scheduledAt());
        order.setAssignedTo(request.assignedTo());
        order.setDowntimeMinutes(request.downtimeMinutes());
        order.setFailureRiskAtCreation(FailureRiskCalculator.estimate(eq, open));
        order.setCreatedBy(actor);
        order.setNotes(request.notes());
        if (order.getStatus() == MaintenanceStatus.SCHEDULED) {
            eq.setStatus(EquipmentStatus.MAINTENANCE);
            equipment.save(eq);
        }
        return toDto(orders.save(order));
    }

    @Transactional
    public ApiDtos.MaintenanceDto updateStatus(Long orderId, ApiDtos.MaintenanceStatusRequest request, String actor) {
        MaintenanceOrder order = orders.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("Work order not found: " + orderId));
        MaintenanceStatus next;
        try {
            next = MaintenanceStatus.valueOf(request.status().toUpperCase());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unknown maintenance status: " + request.status());
        }
        if (order.getStatus() == MaintenanceStatus.COMPLETED || order.getStatus() == MaintenanceStatus.CANCELLED) {
            throw new IllegalStateException("Completed or cancelled work orders cannot be changed");
        }
        order.setStatus(next);
        if (request.assignedTo() != null) {
            order.setAssignedTo(request.assignedTo());
        }
        if (request.downtimeMinutes() != null) {
            order.setDowntimeMinutes(request.downtimeMinutes());
        }
        if (request.notes() != null) {
            order.setNotes(request.notes() + " [status update by " + actor + "]");
        }
        Equipment eq = order.getEquipment();
        if (next == MaintenanceStatus.IN_PROGRESS) {
            eq.setStatus(EquipmentStatus.MAINTENANCE);
        } else if (next == MaintenanceStatus.COMPLETED) {
            order.setCompletedAt(Instant.now());
            eq.setStatus(EquipmentStatus.RUNNING);
            eq.setLastMaintenanceAt(Instant.now());
            double condition = eq.getConditionScore() == null ? 100 : eq.getConditionScore();
            eq.setConditionScore(Math.min(100.0, condition + 12.0));
        } else if (next == MaintenanceStatus.CANCELLED) {
            long remaining = orders.countByEquipmentIdAndStatusIn(eq.getId(), ACTIVE_STATUSES);
            if (remaining == 0) {
                eq.setStatus(EquipmentStatus.RUNNING);
            }
        }
        equipment.save(eq);
        return toDto(orders.save(order));
    }

    private ApiDtos.MaintenanceDto toDto(MaintenanceOrder o) {
        return new ApiDtos.MaintenanceDto(o.getId(), o.getEquipment().getId(), o.getEquipment().getTag(),
                o.getCode(), o.getTitle(), o.getDescription(), o.getPriority().name(), o.getStatus().name(),
                o.getReportedAt(), o.getScheduledAt(), o.getCompletedAt(), o.getAssignedTo(),
                o.getDowntimeMinutes(), o.getFailureRiskAtCreation(), o.getCreatedBy(), o.getNotes());
    }
}
