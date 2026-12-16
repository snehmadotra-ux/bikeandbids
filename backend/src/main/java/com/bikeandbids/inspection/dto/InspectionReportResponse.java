package com.bikeandbids.inspection.dto;

import com.bikeandbids.inspection.model.CheckStatus;
import com.bikeandbids.inspection.model.InspectionChecklistTemplate;
import com.bikeandbids.inspection.model.InspectionItem;
import com.bikeandbids.inspection.model.InspectionReport;
import com.bikeandbids.inspection.model.InspectionVerdict;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record InspectionReportResponse(
        Long id,
        Long bookingId,
        int engineScore,
        int frameScore,
        int electricalScore,
        boolean rcChassisMatched,
        boolean odoTamperFlag,
        BigDecimal pendingChallans,
        BigDecimal repairDeduction,
        BigDecimal originalAgreedPrice,
        BigDecimal adjustedPayableAmount,
        InspectionVerdict verdict,
        String mechanicNotes,
        Instant completedAt,
        List<ItemDto> items
) {
    public record ItemDto(
            Long id,
            String category,
            String itemName,
            CheckStatus checkStatus,
            BigDecimal repairEstimate,
            String photoUrl,
            String notes
    ) {
        public static ItemDto from(InspectionItem item) {
            return new ItemDto(
                    item.getId(),
                    item.getCategory(),
                    item.getItemName(),
                    item.getCheckStatus(),
                    item.getRepairEstimate(),
                    item.getPhotoUrl(),
                    item.getNotes()
            );
        }
    }

    public record ChecklistTemplateDto(Long id, String category, String itemName, boolean critical, int sortOrder) {
        public static ChecklistTemplateDto from(InspectionChecklistTemplate template) {
            return new ChecklistTemplateDto(
                    template.getId(),
                    template.getCategory(),
                    template.getItemName(),
                    template.isCritical(),
                    template.getSortOrder()
            );
        }
    }

    public static InspectionReportResponse from(
            InspectionReport report,
            BigDecimal agreedPrice,
            List<InspectionItem> items
    ) {
        BigDecimal adjusted = agreedPrice.subtract(report.getRepairDeduction()).max(BigDecimal.ZERO);
        return new InspectionReportResponse(
                report.getId(),
                report.getBooking().getId(),
                report.getEngineScore(),
                report.getFrameScore(),
                report.getElectricalScore(),
                report.isRcChassisMatched(),
                report.isOdoTamperFlag(),
                report.getPendingChallans(),
                report.getRepairDeduction(),
                agreedPrice,
                adjusted,
                report.getVerdict(),
                report.getMechanicNotes(),
                report.getCompletedAt(),
                items.stream().map(ItemDto::from).toList()
        );
    }
}
