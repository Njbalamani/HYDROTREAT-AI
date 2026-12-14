package com.hydrotreat.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.ComplianceReport;
import com.hydrotreat.ai.domain.ComplianceRule;
import com.hydrotreat.ai.domain.DomainEnums.LimitStatus;
import com.hydrotreat.ai.domain.DomainEnums.ReportStatus;
import com.hydrotreat.ai.domain.DomainEnums.ResultStatus;
import com.hydrotreat.ai.domain.DomainEnums.SampleType;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.WaterQualityResult;
import com.hydrotreat.ai.domain.WaterSample;
import com.hydrotreat.ai.repository.ComplianceReportRepository;
import com.hydrotreat.ai.repository.ComplianceRuleRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.repository.WaterQualityResultRepository;
import com.hydrotreat.ai.repository.WaterSampleRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
public class ComplianceService {

    private final ComplianceRuleRepository rules;
    private final ComplianceReportRepository reports;
    private final WaterSampleRepository samples;
    private final WaterQualityResultRepository results;
    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final ObjectMapper objectMapper;

    public ComplianceService(ComplianceRuleRepository rules, ComplianceReportRepository reports,
                             WaterSampleRepository samples, WaterQualityResultRepository results,
                             TreatmentPlantRepository plants, TreatmentStageRepository stages,
                             ObjectMapper objectMapper) {
        this.rules = rules;
        this.reports = reports;
        this.samples = samples;
        this.results = results;
        this.plants = plants;
        this.stages = stages;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ApiDtos.RuleDto createRule(ApiDtos.RuleRequest request) {
        validateRule(request);
        ComplianceRule rule = new ComplianceRule();
        apply(rule, request);
        rule.setActive(true);
        return toRuleDto(rules.save(rule));
    }

    @Transactional
    public ApiDtos.RuleDto updateRule(Long id, ApiDtos.RuleRequest request) {
        validateRule(request);
        ComplianceRule rule = rules.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Rule not found: " + id));
        apply(rule, request);
        return toRuleDto(rules.save(rule));
    }

    @Transactional
    public ApiDtos.RuleDto deactivateRule(Long id) {
        ComplianceRule rule = rules.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Rule not found: " + id));
        rule.setActive(false);
        return toRuleDto(rules.save(rule));
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.RuleDto> rules(Long plantId) {
        List<ComplianceRule> list = plantId == null ? rules.findAllByOrderByParameterAsc()
                : rules.findActiveForPlant(plantId);
        return list.stream().map(this::toRuleDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.SampleDto> samples(Long plantId) {
        return samples.findByPlantIdOrderBySampledAtDesc(plantId).stream()
                .map(s -> new ApiDtos.SampleDto(s.getId(), s.getSampleCode(),
                        s.getStage() == null ? null : s.getStage().getId(),
                        s.getSensor() == null ? null : s.getSensor().getId(),
                        s.getSampledAt(), s.getSampledBy(), s.getSamplingPoint(), s.getSampleType().name(),
                        s.getNotes()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ResultDto> results(Long plantId, Instant from, Instant to) {
        Instant start = from == null ? Instant.now().minus(90, ChronoUnit.DAYS) : from;
        Instant end = to == null ? Instant.now() : to;
        return results.findBySamplePlantIdAndAnalyzedAtBetweenOrderByAnalyzedAtAsc(plantId, start, end).stream()
                .map(this::toResultDto).toList();
    }

    @Transactional
    public ApiDtos.SampleDto createSample(Long plantId, ApiDtos.SampleRequest request, String actor) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        if (request.samplingPoint() == null || request.samplingPoint().isBlank()) {
            throw new IllegalArgumentException("samplingPoint is required");
        }
        WaterSample sample = new WaterSample();
        sample.setPlant(plant);
        sample.setSampleCode("SMP-" + Instant.now().toEpochMilli() + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        sample.setSampledAt(request.sampledAt() == null ? Instant.now() : request.sampledAt());
        sample.setSampledBy(actor);
        sample.setSamplingPoint(request.samplingPoint());
        sample.setSampleType(parseSampleType(request.sampleType()));
        sample.setNotes(request.notes());
        if (request.stageId() != null) {
            sample.setStage(stages.findById(request.stageId())
                    .orElseThrow(() -> new NoSuchElementException("Stage not found: " + request.stageId())));
        }
        WaterSample saved = samples.save(sample);
        return new ApiDtos.SampleDto(saved.getId(), saved.getSampleCode(),
                request.stageId(), request.sensorId(), saved.getSampledAt(), saved.getSampledBy(),
                saved.getSamplingPoint(), saved.getSampleType().name(), saved.getNotes());
    }

    @Transactional
    public ApiDtos.ResultDto addResult(Long sampleId, ApiDtos.ResultRequest request) {
        WaterSample sample = samples.findById(sampleId)
                .orElseThrow(() -> new NoSuchElementException("Sample not found: " + sampleId));
        if (request.parameter() == null || request.parameter().isBlank() || request.value() == null
                || request.unit() == null || request.unit().isBlank()) {
            throw new IllegalArgumentException("parameter, value and unit are required");
        }
        WaterQualityResult result = new WaterQualityResult();
        result.setSample(sample);
        result.setParameter(request.parameter().trim().toUpperCase());
        result.setValue(request.value());
        result.setUnit(request.unit());
        result.setMethod(request.method());
        result.setLaboratory(request.laboratory());
        result.setAnalyzedAt(request.analyzedAt() == null ? Instant.now() : request.analyzedAt());
        result.setResultStatus(parseResultStatus(request.resultStatus()));
        result.setNotes(request.notes());
        Optional<ComplianceRule> rule = matchingRule(sample.getPlant().getId(), result.getParameter(), result.getUnit(),
                result.getAnalyzedAt());
        result.setLimitStatus(rule.map(r -> WaterQualityCalculator.evaluateLimit(result.getValue(), r))
                .orElse(LimitStatus.UNKNOWN));
        return toResultDto(results.save(result));
    }

    @Transactional
    public ApiDtos.ReportDto generateReport(Long plantId, ApiDtos.ReportRequest request, String actor) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        Instant end = request == null || request.periodEnd() == null ? Instant.now() : request.periodEnd();
        Instant start = request == null || request.periodStart() == null
                ? end.minus(30, ChronoUnit.DAYS) : request.periodStart();
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("periodStart must be before periodEnd");
        }
        List<WaterQualityResult> periodResults =
                results.findBySamplePlantIdAndAnalyzedAtBetweenOrderByAnalyzedAtAsc(plantId, start, end);
        List<ComplianceRule> activeRules = rules.findActiveForPlant(plantId);

        List<LinkedHashMap<String, Object>> findings = new ArrayList<>();
        int exceeded = 0;
        int within = 0;
        int unknown = 0;
        int mappedResults = 0;
        for (ComplianceRule rule : activeRules) {
            List<WaterQualityResult> matching = periodResults.stream()
                    .filter(r -> r.getParameter().equalsIgnoreCase(rule.getParameter())
                            && r.getUnit().equalsIgnoreCase(rule.getUnit()))
                    .toList();
            long ruleExceeded = matching.stream()
                    .filter(r -> WaterQualityCalculator.evaluateLimit(r.getValue(), rule) == LimitStatus.EXCEEDED)
                    .count();
            double min = matching.stream().mapToDouble(WaterQualityResult::getValue).min().orElse(Double.NaN);
            double max = matching.stream().mapToDouble(WaterQualityResult::getValue).max().orElse(Double.NaN);
            double avg = matching.stream().mapToDouble(WaterQualityResult::getValue).average().orElse(Double.NaN);
            LinkedHashMap<String, Object> finding = new LinkedHashMap<>();
            finding.put("parameter", rule.getParameter());
            finding.put("unit", rule.getUnit());
            finding.put("configuredMin", rule.getMinValue());
            finding.put("configuredMax", rule.getMaxValue());
            finding.put("jurisdiction", rule.getJurisdiction());
            finding.put("legalSource", rule.getLegalSource());
            finding.put("ruleVersion", rule.getRuleVersion());
            finding.put("resultCount", matching.size());
            finding.put("exceedances", ruleExceeded);
            finding.put("observedMin", Double.isNaN(min) ? null : WaterQualityCalculator.round(min, 3));
            finding.put("observedMax", Double.isNaN(max) ? null : WaterQualityCalculator.round(max, 3));
            finding.put("observedAvg", Double.isNaN(avg) ? null : WaterQualityCalculator.round(avg, 3));
            finding.put("status", matching.isEmpty() ? "NO_DATA"
                    : ruleExceeded > 0 ? "EXCEEDANCE_OBSERVED" : "WITHIN_CONFIGURED_LIMIT");
            findings.add(finding);
            exceeded += (int) ruleExceeded;
            within += (int) (matching.size() - ruleExceeded);
            mappedResults += matching.size();
        }
        unknown = Math.max(0, periodResults.size() - mappedResults);

        LinkedHashMap<String, Object> summary = new LinkedHashMap<>();
        summary.put("plant", plant.getName());
        summary.put("periodStart", start.toString());
        summary.put("periodEnd", end.toString());
        summary.put("totalLabResults", periodResults.size());
        summary.put("resultsMappedToRules", mappedResults);
        summary.put("resultsWithoutRule", unknown);
        summary.put("resultsWithinLimit", within);
        summary.put("resultsExceedingLimit", exceeded);
        summary.put("rulesEvaluated", activeRules.size());
        summary.put("dataProvenance", "Seed/demo data is synthetic. Laboratory results must be verified against "
                + "the site permit and accredited laboratory records before regulatory use.");
        summary.put("disclaimer", "This report evaluates stored results against operator-configured demonstration "
                + "thresholds. HYDROTREAT AI does not determine legal compliance and does not replace the competent authority.");

        ComplianceReport report = new ComplianceReport();
        report.setPlant(plant);
        report.setReportCode("CR-" + Instant.now().toEpochMilli() + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        report.setPeriodStart(start);
        report.setPeriodEnd(end);
        report.setGeneratedAt(Instant.now());
        report.setGeneratedBy(actor);
        report.setStatus(ReportStatus.DRAFT);
        report.setSummaryJson(writeJson(summary));
        report.setFindingsJson(writeJson(findings));
        return toReportDto(reports.save(report));
    }

    @Transactional
    public ApiDtos.ReportDto submitReport(Long reportId, String actor) {
        ComplianceReport report = requireReport(reportId);
        if (report.getStatus() != ReportStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT reports can be submitted for review");
        }
        if (report.getGeneratedBy().equals(actor)) {
            // Allowed to submit; approval separation is enforced at review time.
        }
        report.setStatus(ReportStatus.PENDING_REVIEW);
        return toReportDto(reports.save(report));
    }

    @Transactional
    public ApiDtos.ReportDto reviewReport(Long reportId, ApiDtos.ReviewRequest request, String actor) {
        ComplianceReport report = requireReport(reportId);
        if (report.getStatus() != ReportStatus.PENDING_REVIEW) {
            throw new IllegalStateException("Only PENDING_REVIEW reports can be reviewed");
        }
        if (request.decision() == null) {
            throw new IllegalArgumentException("decision is required (APPROVED or REJECTED)");
        }
        ReportStatus decision;
        try {
            decision = ReportStatus.valueOf(request.decision().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("decision must be APPROVED or REJECTED");
        }
        if (decision != ReportStatus.APPROVED && decision != ReportStatus.REJECTED) {
            throw new IllegalArgumentException("decision must be APPROVED or REJECTED");
        }
        if (report.getGeneratedBy().equals(actor)) {
            throw new IllegalStateException("Separation of duties: the generator cannot review the same report");
        }
        report.setStatus(decision);
        report.setReviewedBy(actor);
        report.setReviewedAt(Instant.now());
        report.setApprovalNotes(request.notes());
        return toReportDto(reports.save(report));
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ReportDto> reports(Long plantId) {
        return reports.findByPlantIdOrderByGeneratedAtDesc(plantId).stream().map(this::toReportDto).toList();
    }

    private void validateRule(ApiDtos.RuleRequest request) {
        if (request.parameter() == null || request.parameter().isBlank()) {
            throw new IllegalArgumentException("parameter is required");
        }
        if (request.unit() == null || request.unit().isBlank()) {
            throw new IllegalArgumentException("unit is required");
        }
        if (request.jurisdiction() == null || request.jurisdiction().isBlank()) {
            throw new IllegalArgumentException("jurisdiction is required and must identify the authority");
        }
        if (request.legalSource() == null || request.legalSource().isBlank()) {
            throw new IllegalArgumentException("legalSource is required; do not invent legal standards");
        }
        if (request.effectiveFrom() == null) {
            throw new IllegalArgumentException("effectiveFrom is required");
        }
        if (request.minValue() == null && request.maxValue() == null) {
            throw new IllegalArgumentException("At least one of minValue or maxValue is required");
        }
        if (request.minValue() != null && request.maxValue() != null
                && request.minValue() >= request.maxValue()) {
            throw new IllegalArgumentException("minValue must be lower than maxValue");
        }
        if (request.effectiveTo() != null && request.effectiveTo().isBefore(request.effectiveFrom())) {
            throw new IllegalArgumentException("effectiveTo cannot be before effectiveFrom");
        }
    }

    private void apply(ComplianceRule rule, ApiDtos.RuleRequest request) {
        if (request.plantId() != null) {
            rule.setPlant(plants.findById(request.plantId())
                    .orElseThrow(() -> new NoSuchElementException("Plant not found: " + request.plantId())));
        } else {
            rule.setPlant(null);
        }
        rule.setParameter(request.parameter().trim().toUpperCase());
        rule.setMinValue(request.minValue());
        rule.setMaxValue(request.maxValue());
        rule.setUnit(request.unit());
        rule.setJurisdiction(request.jurisdiction());
        rule.setLegalSource(request.legalSource());
        rule.setEffectiveFrom(request.effectiveFrom());
        rule.setEffectiveTo(request.effectiveTo());
        rule.setRuleVersion(request.ruleVersion() == null ? "v1" : request.ruleVersion());
        rule.setNotes(request.notes());
    }

    private Optional<ComplianceRule> matchingRule(Long plantId, String parameter, String unit, Instant at) {
        LocalDate date = at.atZone(java.time.ZoneOffset.UTC).toLocalDate();
        return rules.findActiveForPlant(plantId).stream()
                .filter(r -> r.getParameter().equalsIgnoreCase(parameter))
                .filter(r -> r.getUnit().equalsIgnoreCase(unit))
                .filter(r -> !date.isBefore(r.getEffectiveFrom()))
                .filter(r -> r.getEffectiveTo() == null || !date.isAfter(r.getEffectiveTo()))
                .max(java.util.Comparator.comparing(ComplianceRule::getEffectiveFrom));
    }

    private ComplianceReport requireReport(Long id) {
        return reports.findById(id).orElseThrow(() -> new NoSuchElementException("Report not found: " + id));
    }

    private SampleType parseSampleType(String raw) {
        try {
            return raw == null ? SampleType.GRAB : SampleType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown sample type: " + raw);
        }
    }

    private ResultStatus parseResultStatus(String raw) {
        try {
            return raw == null ? ResultStatus.PRELIMINARY : ResultStatus.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown result status: " + raw);
        }
    }

    private ApiDtos.RuleDto toRuleDto(ComplianceRule r) {
        return new ApiDtos.RuleDto(r.getId(), r.getPlant() == null ? null : r.getPlant().getId(),
                r.getParameter(), r.getMinValue(), r.getMaxValue(), r.getUnit(), r.getJurisdiction(),
                r.getLegalSource(), r.getEffectiveFrom(), r.getEffectiveTo(), r.getRuleVersion(),
                r.getNotes(), r.isActive());
    }

    private ApiDtos.ResultDto toResultDto(WaterQualityResult r) {
        return new ApiDtos.ResultDto(r.getId(), r.getSample().getId(), r.getSample().getSampleCode(),
                r.getParameter(), r.getValue(), r.getUnit(), r.getMethod(), r.getLaboratory(), r.getAnalyzedAt(),
                r.getResultStatus().name(), r.getLimitStatus().name(), r.getNotes());
    }

    private ApiDtos.ReportDto toReportDto(ComplianceReport r) {
        return new ApiDtos.ReportDto(r.getId(), r.getPlant().getId(), r.getReportCode(), r.getPeriodStart(),
                r.getPeriodEnd(), r.getGeneratedAt(), r.getGeneratedBy(), r.getStatus().name(),
                parse(r.getSummaryJson()), parse(r.getFindingsJson()), r.getReviewedBy(), r.getReviewedAt(),
                r.getApprovalNotes());
    }

    private Object parse(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (IOException e) {
            return null;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to serialize report payload", e);
        }
    }
}
