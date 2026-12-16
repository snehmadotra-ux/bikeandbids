package com.bikeandbids.inspection.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.inspection.dto.SubmitInspectionRequest;
import com.bikeandbids.inspection.model.CheckStatus;
import com.bikeandbids.inspection.model.InspectionVerdict;
import com.bikeandbids.inspection.repository.DeliveryBookingRepository;
import com.bikeandbids.inspection.repository.InspectionChecklistTemplateRepository;
import com.bikeandbids.inspection.repository.InspectionItemRepository;
import com.bikeandbids.inspection.repository.InspectionReportRepository;
import com.bikeandbids.vehiclehistory.repository.VehicleVerificationRecordRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class InspectionServiceTest {

    private final InspectionService inspectionService = new InspectionService(
            Mockito.mock(AuthService.class),
            Mockito.mock(DeliveryBookingRepository.class),
            Mockito.mock(InspectionReportRepository.class),
            Mockito.mock(InspectionItemRepository.class),
            Mockito.mock(InspectionChecklistTemplateRepository.class),
            Mockito.mock(VehicleVerificationRecordRepository.class),
            new TimeProvider()
    );

    @Test
    void computesGreenYellowAndRedVerdicts() {
        Set<String> critical = Set.of("chassis number matches vaulted rc");

        SubmitInspectionRequest clean = new SubmitInspectionRequest(
                92, 95, 90, true, false, BigDecimal.ZERO, "Clean bike",
                List.of(new SubmitInspectionRequest.ItemInput(
                        "ENGINE", "Cold start cranking & idle stability", CheckStatus.PASS,
                        BigDecimal.ZERO, true, null, "Smooth"))
        );
        assertThat(inspectionService.computeVerdict(clean, critical, BigDecimal.ZERO, BigDecimal.ZERO))
                .isEqualTo(InspectionVerdict.GREEN);

        SubmitInspectionRequest minorWear = new SubmitInspectionRequest(
                85, 88, 84, true, false, BigDecimal.ZERO, "Brake pads worn",
                List.of(new SubmitInspectionRequest.ItemInput(
                        "SUSPENSION_BRAKES", "Front & rear disc rotor thickness / brake pads", CheckStatus.WARN,
                        new BigDecimal("1800.00"), false, null, "Replace pads"))
        );
        assertThat(inspectionService.computeVerdict(minorWear, critical, new BigDecimal("1800.00"), BigDecimal.ZERO))
                .isEqualTo(InspectionVerdict.YELLOW);

        SubmitInspectionRequest chassisMismatch = new SubmitInspectionRequest(
                90, 90, 90, false, false, BigDecimal.ZERO, "Stamped chassis does not match RC",
                List.of(new SubmitInspectionRequest.ItemInput(
                        "DOCUMENTS_ODOMETER", "Chassis number matches vaulted RC", CheckStatus.FAIL,
                        BigDecimal.ZERO, true, null, "Mismatch"))
        );
        assertThat(inspectionService.computeVerdict(chassisMismatch, critical, BigDecimal.ZERO, BigDecimal.ZERO))
                .isEqualTo(InspectionVerdict.RED);
    }
}
