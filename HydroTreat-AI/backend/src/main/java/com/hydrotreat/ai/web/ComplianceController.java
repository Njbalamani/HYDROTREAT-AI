package com.hydrotreat.ai.web;

import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.service.ComplianceService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ComplianceController {

    private final ComplianceService complianceService;
    private final AuditService auditService;

    public ComplianceController(ComplianceService complianceService, AuditService auditService) {
        this.complianceService = complianceService;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/compliance/rules")
    public List<ApiDtos.RuleDto> rules(@PathVariable Long plantId) {
        return complianceService.rules(plantId);
    }

    @PostMapping("/compliance/rules")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public ApiDtos.RuleDto createRule(@RequestBody ApiDtos.RuleRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest http) {
        ApiDtos.RuleDto dto = complianceService.createRule(request);
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_RULE_CREATED", "ComplianceRule",
                String.valueOf(dto.id()), Map.of("parameter", dto.parameter(), "jurisdiction", dto.jurisdiction()),
                http.getRemoteAddr());
        return dto;
    }

    @PutMapping("/compliance/rules/{id}")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public ApiDtos.RuleDto updateRule(@PathVariable Long id, @RequestBody ApiDtos.RuleRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest http) {
        ApiDtos.RuleDto dto = complianceService.updateRule(id, request);
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_RULE_UPDATED", "ComplianceRule",
                String.valueOf(id), Map.of("parameter", dto.parameter()), http.getRemoteAddr());
        return dto;
    }

    @PatchMapping("/compliance/rules/{id}/deactivate")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public ApiDtos.RuleDto deactivateRule(@PathVariable Long id,
                                          @AuthenticationPrincipal UserPrincipal principal,
                                          HttpServletRequest http) {
        ApiDtos.RuleDto dto = complianceService.deactivateRule(id);
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_RULE_DEACTIVATED", "ComplianceRule",
                String.valueOf(id), Map.of("parameter", dto.parameter()), http.getRemoteAddr());
        return dto;
    }

    @GetMapping("/plants/{plantId}/compliance/samples")
    public List<ApiDtos.SampleDto> samples(@PathVariable Long plantId) {
        return complianceService.samples(plantId);
    }

    @PostMapping("/plants/{plantId}/compliance/samples")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.SampleDto createSample(@PathVariable Long plantId,
                                          @RequestBody ApiDtos.SampleRequest request,
                                          @AuthenticationPrincipal UserPrincipal principal,
                                          HttpServletRequest http) {
        ApiDtos.SampleDto dto = complianceService.createSample(plantId, request, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "WATER_SAMPLE_CREATED", "WaterSample",
                String.valueOf(dto.id()), Map.of("sampleCode", dto.sampleCode()), http.getRemoteAddr());
        return dto;
    }

    @PostMapping("/compliance/samples/{sampleId}/results")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.ResultDto addResult(@PathVariable Long sampleId,
                                       @RequestBody ApiDtos.ResultRequest request,
                                       @AuthenticationPrincipal UserPrincipal principal,
                                       HttpServletRequest http) {
        ApiDtos.ResultDto dto = complianceService.addResult(sampleId, request);
        auditService.record(principal.getUsername(), "USER", "LAB_RESULT_RECORDED", "WaterQualityResult",
                String.valueOf(dto.id()), Map.of("sampleId", sampleId, "parameter", dto.parameter(),
                        "limitStatus", dto.limitStatus()), http.getRemoteAddr());
        return dto;
    }

    @GetMapping("/plants/{plantId}/compliance/results")
    public List<ApiDtos.ResultDto> results(
            @PathVariable Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return complianceService.results(plantId, from, to);
    }

    @GetMapping("/plants/{plantId}/compliance/reports")
    public List<ApiDtos.ReportDto> reports(@PathVariable Long plantId) {
        return complianceService.reports(plantId);
    }

    @PostMapping("/plants/{plantId}/compliance/reports")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.ReportDto generateReport(@PathVariable Long plantId,
                                            @RequestBody(required = false) ApiDtos.ReportRequest request,
                                            @AuthenticationPrincipal UserPrincipal principal,
                                            HttpServletRequest http) {
        ApiDtos.ReportDto dto = complianceService.generateReport(plantId, request, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_REPORT_GENERATED", "ComplianceReport",
                String.valueOf(dto.id()), Map.of("reportCode", dto.reportCode()), http.getRemoteAddr());
        return dto;
    }

    @PatchMapping("/compliance/reports/{id}/submit")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.ReportDto submit(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal,
                                    HttpServletRequest http) {
        ApiDtos.ReportDto dto = complianceService.submitReport(id, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_REPORT_SUBMITTED", "ComplianceReport",
                String.valueOf(id), Map.of("status", dto.status()), http.getRemoteAddr());
        return dto;
    }

    @PatchMapping("/compliance/reports/{id}/review")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public ApiDtos.ReportDto review(@PathVariable Long id, @RequestBody ApiDtos.ReviewRequest request,
                                    @AuthenticationPrincipal UserPrincipal principal,
                                    HttpServletRequest http) {
        ApiDtos.ReportDto dto = complianceService.reviewReport(id, request, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "COMPLIANCE_REPORT_REVIEWED", "ComplianceReport",
                String.valueOf(id), Map.of("status", dto.status()), http.getRemoteAddr());
        return dto;
    }
}
