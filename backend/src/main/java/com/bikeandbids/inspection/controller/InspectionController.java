package com.bikeandbids.inspection.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.inspection.dto.InspectionReportResponse;
import com.bikeandbids.inspection.dto.SubmitInspectionRequest;
import com.bikeandbids.inspection.service.InspectionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping("/inspections/checklist-templates")
    public ApiResponse<List<InspectionReportResponse.ChecklistTemplateDto>> checklistTemplates() {
        return ApiResponse.ok(inspectionService.getChecklistTemplates());
    }

    @PostMapping("/bookings/{bookingId}/inspection")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MECHANIC')")
    public ApiResponse<InspectionReportResponse> submitInspection(
            Authentication authentication,
            @PathVariable Long bookingId,
            @Valid @RequestBody SubmitInspectionRequest request
    ) {
        return ApiResponse.ok("Inspection report submitted", inspectionService.submitInspection(authentication, bookingId, request));
    }

    @GetMapping("/bookings/{bookingId}/inspection")
    public ApiResponse<InspectionReportResponse> getReport(
            Authentication authentication,
            @PathVariable Long bookingId
    ) {
        return ApiResponse.ok(inspectionService.getReport(authentication, bookingId));
    }
}
