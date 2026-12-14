package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.service.DashboardService;
import com.hydrotreat.ai.service.PlantTwinService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.hydrotreat.ai.web.dto.TwinDtos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class PlantController {

    private final TreatmentPlantRepository plants;
    private final PlantTwinService twinService;
    private final DashboardService dashboardService;

    public PlantController(TreatmentPlantRepository plants, PlantTwinService twinService,
                           DashboardService dashboardService) {
        this.plants = plants;
        this.twinService = twinService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/plants")
    public List<TwinDtos.PlantRef> plants() {
        return plants.findAllByOrderByNameAsc().stream().map(this::toRef).toList();
    }

    @GetMapping("/plants/{id}")
    public TwinDtos.PlantRef plant(@PathVariable Long id) {
        return toRef(require(id));
    }

    @GetMapping("/plants/{id}/twin")
    public TwinDtos.TwinResponse twin(@PathVariable Long id) {
        return twinService.twin(id);
    }

    @GetMapping("/plants/{id}/dashboard")
    public ApiDtos.DashboardDto dashboard(@PathVariable Long id) {
        return dashboardService.dashboard(id);
    }

    private TreatmentPlant require(Long id) {
        return plants.findById(id).orElseThrow(() -> new NoSuchElementException("Plant not found: " + id));
    }

    private TwinDtos.PlantRef toRef(TreatmentPlant p) {
        return new TwinDtos.PlantRef(p.getId(), p.getCode(), p.getName(), p.getLocation(),
                p.getJurisdiction(), p.getDesignCapacityM3d(), p.getTimezone(), p.getDescription());
    }
}
