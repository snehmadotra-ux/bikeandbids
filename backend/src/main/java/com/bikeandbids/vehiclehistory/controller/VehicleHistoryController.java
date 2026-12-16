package com.bikeandbids.vehiclehistory.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.vehiclehistory.dto.MechanicVerificationDossierResponse;
import com.bikeandbids.vehiclehistory.dto.StartVerificationRequest;
import com.bikeandbids.vehiclehistory.dto.StartVerificationResponse;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import com.bikeandbids.vehiclehistory.service.VehicleHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
public class VehicleHistoryController {

    private final VehicleHistoryService vehicleHistoryService;

    public VehicleHistoryController(VehicleHistoryService vehicleHistoryService) {
        this.vehicleHistoryService = vehicleHistoryService;
    }

    @PostMapping("/listings/{listingId}/verification/digilocker/start")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<StartVerificationResponse> startDigiLockerConsent(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody StartVerificationRequest request,
            HttpServletRequest servletRequest
    ) {
        String callbackUri = ServletUriComponentsBuilder.fromContextPath(servletRequest)
                .path("/api/v1/auth/digilocker/callback")
                .toUriString();
        return ApiResponse.ok(
                "Consent recorded; proceed to DigiLocker verification",
                vehicleHistoryService.startDigiLockerConsent(authentication, listingId, request, callbackUri)
        );
    }

    @GetMapping("/auth/digilocker/callback")
    public ApiResponse<VerificationBadgeResponse> digilockerCallback(
            @RequestParam("code") String code,
            @RequestParam("state") String state,
            @RequestParam(name = "regHint", required = false) String regHint
    ) {
        return ApiResponse.ok(
                "Vehicle RC & challan snapshot encrypted and verified",
                vehicleHistoryService.completeDigiLockerCallback(code, state, regHint)
        );
    }

    @GetMapping("/listings/{listingId}/verification")
    public ApiResponse<VerificationBadgeResponse> publicBadges(@PathVariable Long listingId) {
        return ApiResponse.ok(vehicleHistoryService.getPublicBadges(listingId));
    }

    @DeleteMapping("/listings/{listingId}/verification")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<Void> revokeVerification(
            Authentication authentication,
            @PathVariable Long listingId
    ) {
        vehicleHistoryService.revokeVerification(authentication, listingId);
        return ApiResponse.ok("Seller verification consent revoked and PII purged", null);
    }

    @GetMapping("/bookings/{bookingId}/verification-dossier")
    @PreAuthorize("hasRole('MECHANIC')")
    public ApiResponse<MechanicVerificationDossierResponse> mechanicDossier(
            Authentication authentication,
            @PathVariable Long bookingId
    ) {
        return ApiResponse.ok(vehicleHistoryService.getMechanicDossier(authentication, bookingId));
    }
}
