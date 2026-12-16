package com.bikeandbids.inspection.service;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ConflictException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.inspection.dto.InspectionReportResponse;
import com.bikeandbids.inspection.dto.SubmitInspectionRequest;
import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.CheckStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.model.InspectionChecklistTemplate;
import com.bikeandbids.inspection.model.InspectionItem;
import com.bikeandbids.inspection.model.InspectionReport;
import com.bikeandbids.inspection.model.InspectionVerdict;
import com.bikeandbids.inspection.repository.DeliveryBookingRepository;
import com.bikeandbids.inspection.repository.InspectionChecklistTemplateRepository;
import com.bikeandbids.inspection.repository.InspectionItemRepository;
import com.bikeandbids.inspection.repository.InspectionReportRepository;
import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import com.bikeandbids.vehiclehistory.repository.VehicleVerificationRecordRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InspectionService {

    private final AuthService authService;
    private final DeliveryBookingRepository bookingRepository;
    private final InspectionReportRepository reportRepository;
    private final InspectionItemRepository itemRepository;
    private final InspectionChecklistTemplateRepository templateRepository;
    private final VehicleVerificationRecordRepository verificationRepository;
    private final TimeProvider timeProvider;

    public InspectionService(
            AuthService authService,
            DeliveryBookingRepository bookingRepository,
            InspectionReportRepository reportRepository,
            InspectionItemRepository itemRepository,
            InspectionChecklistTemplateRepository templateRepository,
            VehicleVerificationRecordRepository verificationRepository,
            TimeProvider timeProvider
    ) {
        this.authService = authService;
        this.bookingRepository = bookingRepository;
        this.reportRepository = reportRepository;
        this.itemRepository = itemRepository;
        this.templateRepository = templateRepository;
        this.verificationRepository = verificationRepository;
        this.timeProvider = timeProvider;
    }

    @Transactional(readOnly = true)
    public List<InspectionReportResponse.ChecklistTemplateDto> getChecklistTemplates() {
        return templateRepository.findAllByOrderBySortOrderAsc()
                .stream()
                .map(InspectionReportResponse.ChecklistTemplateDto::from)
                .toList();
    }

    @Transactional
    public InspectionReportResponse submitInspection(Authentication auth, Long bookingId, SubmitInspectionRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = bookingRepository.findWithParticipantsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery booking not found: " + bookingId));

        if (booking.getMechanic() == null || !booking.getMechanic().getUser().getId().equals(caller.getId())) {
            throw new ForbiddenAccessException("Only the assigned mechanic can submit this inspection report");
        }
        if (booking.getStatus() != BookingStatus.MECHANIC_ASSIGNED
                && booking.getStatus() != BookingStatus.INSPECTION_LIVE) {
            throw new BusinessRuleException(
                    "Inspection report can only be submitted while booking is MECHANIC_ASSIGNED or INSPECTION_LIVE");
        }
        if (reportRepository.findByBookingId(bookingId).isPresent()) {
            throw new ConflictException("Inspection report already submitted for booking " + bookingId);
        }

        Set<String> criticalTemplateNames = templateRepository.findAllByOrderBySortOrderAsc()
                .stream()
                .filter(InspectionChecklistTemplate::isCritical)
                .map(t -> t.getItemName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        BigDecimal repairDeduction = request.items().stream()
                .map(item -> item.repairEstimate() != null ? item.repairEstimate() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingChallans = request.pendingChallans();
        if (pendingChallans == null) {
            pendingChallans = verificationRepository.findByListingId(booking.getListing().getId())
                    .map(VehicleVerificationRecord::getPendingChallanTotal)
                    .orElse(BigDecimal.ZERO);
        }

        InspectionVerdict verdict = computeVerdict(request, criticalTemplateNames, repairDeduction, pendingChallans);
        Instant now = timeProvider.now();

        InspectionReport report = reportRepository.save(new InspectionReport(
                booking,
                request.engineScore(),
                request.frameScore(),
                request.electricalScore(),
                request.rcChassisMatched(),
                request.odoTamperFlag(),
                pendingChallans,
                repairDeduction,
                verdict,
                request.mechanicNotes(),
                now
        ));

        List<InspectionItem> savedItems = itemRepository.saveAll(
                request.items().stream()
                        .map(item -> new InspectionItem(
                                report,
                                item.category().trim(),
                                item.itemName().trim(),
                                item.checkStatus(),
                                item.repairEstimate() != null ? item.repairEstimate() : BigDecimal.ZERO,
                                item.photoUrl(),
                                item.notes()
                        ))
                        .toList()
        );

        booking.transitionStatus(switch (verdict) {
            case GREEN -> BookingStatus.VERDICT_GREEN;
            case YELLOW -> BookingStatus.VERDICT_YELLOW;
            case RED -> BookingStatus.VERDICT_RED;
        });
        booking.getMechanic().incrementCompletedInspections();

        return InspectionReportResponse.from(report, booking.getAgreedPrice(), savedItems);
    }

    @Transactional(readOnly = true)
    public InspectionReportResponse getReport(Authentication auth, Long bookingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = bookingRepository.findWithParticipantsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery booking not found: " + bookingId));

        boolean isParticipant = booking.getBuyer().getId().equals(caller.getId())
                || booking.getSeller().getId().equals(caller.getId())
                || (booking.getMechanic() != null && booking.getMechanic().getUser().getId().equals(caller.getId()));
        if (!isParticipant && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("You cannot view this inspection report");
        }

        InspectionReport report = reportRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Inspection report not found for booking " + bookingId));
        List<InspectionItem> items = itemRepository.findByReportIdOrderByIdAsc(report.getId());
        return InspectionReportResponse.from(report, booking.getAgreedPrice(), items);
    }

    public InspectionVerdict computeVerdict(
            SubmitInspectionRequest request,
            Set<String> criticalTemplateNames,
            BigDecimal repairDeduction,
            BigDecimal pendingChallans
    ) {
        double avgScore = (request.engineScore() + request.frameScore() + request.electricalScore()) / 3.0;
        boolean criticalFailure = request.items().stream()
                .anyMatch(item -> item.checkStatus() == CheckStatus.FAIL
                        && (item.critical()
                        || criticalTemplateNames.contains(item.itemName().trim().toLowerCase(Locale.ROOT))));

        if (!request.rcChassisMatched() || request.odoTamperFlag() || criticalFailure || avgScore < 50.0) {
            return InspectionVerdict.RED;
        }

        boolean anyWarningOrFail = request.items().stream()
                .anyMatch(item -> item.checkStatus() != CheckStatus.PASS);
        int minScore = Math.min(request.engineScore(), Math.min(request.frameScore(), request.electricalScore()));
        if (repairDeduction.compareTo(BigDecimal.ZERO) > 0
                || pendingChallans.compareTo(BigDecimal.ZERO) > 0
                || anyWarningOrFail
                || minScore < 80) {
            return InspectionVerdict.YELLOW;
        }

        return InspectionVerdict.GREEN;
    }
}
