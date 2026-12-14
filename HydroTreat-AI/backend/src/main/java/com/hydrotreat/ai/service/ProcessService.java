package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.TreatmentProcessRecord;
import com.hydrotreat.ai.domain.TreatmentStage;
import com.hydrotreat.ai.repository.TreatmentProcessRecordRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ProcessService {

    private final TreatmentProcessRecordRepository records;
    private final TreatmentStageRepository stages;

    public ProcessService(TreatmentProcessRecordRepository records, TreatmentStageRepository stages) {
        this.records = records;
        this.stages = stages;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ProcessRecordDto> records(Long plantId, Instant from, Instant to, Long stageId) {
        List<TreatmentProcessRecord> list = stageId == null
                ? records.findByPlantIdAndRecordedAtBetweenOrderByRecordedAtAsc(plantId, from, to)
                : records.findByStageIdAndRecordedAtBetweenOrderByRecordedAtAsc(stageId, from, to);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ApiDtos.ProcessRecordDto latest(Long plantId) {
        return records.findFirstByPlantIdOrderByRecordedAtDesc(plantId)
                .map(this::toDto)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.EfficiencyDto> efficiencyForPlant(Long plantId, Instant from, Instant to) {
        List<TreatmentStage> stageList = stages.findByPlantIdOrderBySequenceNoAsc(plantId);
        List<ApiDtos.EfficiencyDto> out = new ArrayList<>();
        for (TreatmentStage stage : stageList) {
            List<TreatmentProcessRecord> stageRecords = records
                    .findByStageIdAndRecordedAtBetweenOrderByRecordedAtAsc(stage.getId(), from, to);
            out.add(efficiency(stage, stageRecords, from, to));
        }
        return out;
    }

    private ApiDtos.EfficiencyDto efficiency(TreatmentStage stage, List<TreatmentProcessRecord> list,
                                             Instant from, Instant to) {
        if (list.isEmpty()) {
            return new ApiDtos.EfficiencyDto(stage.getId(), stage.getCode(), stage.getName(),
                    null, null, null, 0, true, from, to);
        }
        double codIn = 0, codOut = 0, bodIn = 0, bodOut = 0, tssIn = 0, tssOut = 0;
        int codN = 0, bodN = 0, tssN = 0;
        for (TreatmentProcessRecord r : list) {
            if (r.getCodIn() != null && r.getCodOut() != null) {
                codIn += r.getCodIn();
                codOut += r.getCodOut();
                codN++;
            }
            if (r.getBodIn() != null && r.getBodOut() != null) {
                bodIn += r.getBodIn();
                bodOut += r.getBodOut();
                bodN++;
            }
            if (r.getTssIn() != null && r.getTssOut() != null) {
                tssIn += r.getTssIn();
                tssOut += r.getTssOut();
                tssN++;
            }
        }
        return new ApiDtos.EfficiencyDto(stage.getId(), stage.getCode(), stage.getName(),
                codN == 0 ? null : WaterQualityCalculator.removalPercent(codIn / codN, codOut / codN),
                bodN == 0 ? null : WaterQualityCalculator.removalPercent(bodIn / bodN, bodOut / bodN),
                tssN == 0 ? null : WaterQualityCalculator.removalPercent(tssIn / tssN, tssOut / tssN),
                list.size(), false, from, to);
    }

    @Transactional(readOnly = true)
    public ApiDtos.ProcessRecordDto toDto(TreatmentProcessRecord r) {
        return new ApiDtos.ProcessRecordDto(r.getId(),
                r.getStage() == null ? null : r.getStage().getId(),
                r.getStage() == null ? null : r.getStage().getCode(),
                r.getRecordedAt(), r.getInfluentFlowM3h(), r.getEffluentFlowM3h(), r.getPh(),
                r.getCodIn(), r.getCodOut(), r.getBodIn(), r.getBodOut(), r.getTssIn(), r.getTssOut(),
                r.getDissolvedOxygen(), r.getEnergyKwh(), r.getChemicalDoseKg(), r.isSynthetic());
    }

    @Transactional(readOnly = true)
    public TreatmentStage requireStage(Long id) {
        return stages.findById(id).orElseThrow(() -> new NoSuchElementException("Stage not found: " + id));
    }
}
