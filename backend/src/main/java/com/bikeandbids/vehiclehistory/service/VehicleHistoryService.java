package com.bikeandbids.vehiclehistory.service;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.security.PiiEncryptionService;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.repository.DeliveryBookingRepository;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.repository.BikeListingRepository;
import com.bikeandbids.vehiclehistory.client.ChallanLookupClient;
import com.bikeandbids.vehiclehistory.client.RcVerificationClient;
import com.bikeandbids.vehiclehistory.dto.MechanicVerificationDossierResponse;
import com.bikeandbids.vehiclehistory.dto.StartVerificationRequest;
import com.bikeandbids.vehiclehistory.dto.StartVerificationResponse;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import com.bikeandbids.vehiclehistory.model.ChallanRecord;
import com.bikeandbids.vehiclehistory.model.ConsentAuditLog;
import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import com.bikeandbids.vehiclehistory.model.VerificationAccessLog;
import com.bikeandbids.vehiclehistory.repository.ChallanRecordRepository;
import com.bikeandbids.vehiclehistory.repository.ConsentAuditLogRepository;
import com.bikeandbids.vehiclehistory.repository.VehicleVerificationRecordRepository;
import com.bikeandbids.vehiclehistory.repository.VerificationAccessLogRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleHistoryService {

    private static final String DEFAULT_CONSENT_PURPOSE =
            "Seller consent for DigiLocker RC & eChallan verification during delivery inspection";
    private static final String PROVIDER_NAME = "DIGILOCKER_API_SETU";
    private static final String SCOPE_RC_CHALLAN = "RC_AND_ECHALLAN_READ";

    private final AuthService authService;
    private final BikeListingRepository listingRepository;
    private final DeliveryBookingRepository bookingRepository;
    private final VehicleVerificationRecordRepository verificationRepository;
    private final ChallanRecordRepository challanRepository;
    private final ConsentAuditLogRepository consentRepository;
    private final VerificationAccessLogRepository accessLogRepository;
    private final RcVerificationClient rcClient;
    private final ChallanLookupClient challanClient;
    private final PiiEncryptionService piiEncryptionService;
    private final MechanicDossierAccessGuard dossierAccessGuard;
    private final TimeProvider timeProvider;

    public VehicleHistoryService(
            AuthService authService,
            BikeListingRepository listingRepository,
            DeliveryBookingRepository bookingRepository,
            VehicleVerificationRecordRepository verificationRepository,
            ChallanRecordRepository challanRepository,
            ConsentAuditLogRepository consentRepository,
            VerificationAccessLogRepository accessLogRepository,
            RcVerificationClient rcClient,
            ChallanLookupClient challanClient,
            PiiEncryptionService piiEncryptionService,
            MechanicDossierAccessGuard dossierAccessGuard,
            TimeProvider timeProvider
    ) {
        this.authService = authService;
        this.listingRepository = listingRepository;
        this.bookingRepository = bookingRepository;
        this.verificationRepository = verificationRepository;
        this.challanRepository = challanRepository;
        this.consentRepository = consentRepository;
        this.accessLogRepository = accessLogRepository;
        this.rcClient = rcClient;
        this.challanClient = challanClient;
        this.piiEncryptionService = piiEncryptionService;
        this.dossierAccessGuard = dossierAccessGuard;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public StartVerificationResponse startDigiLockerConsent(
            Authentication auth,
            Long listingId,
            StartVerificationRequest request,
            String callbackUri
    ) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        assertSellerOrAdmin(listing, caller);

        if (request == null || !request.consentGranted()) {
            throw new BusinessRuleException("Explicit seller consent is required");
        }

        String purpose = (request.consentPurpose() == null || request.consentPurpose().isBlank())
                ? DEFAULT_CONSENT_PURPOSE
                : request.consentPurpose().trim();
        String oauthState = UUID.randomUUID().toString();
        Instant now = timeProvider.now();

        consentRepository.save(new ConsentAuditLog(
                caller,
                listing,
                PROVIDER_NAME,
                purpose,
                SCOPE_RC_CHALLAN,
                oauthState,
                now
        ));

        String authUrl = rcClient.buildAuthorizationUrl(oauthState, callbackUri);
        return new StartVerificationResponse(listingId, oauthState, authUrl, now);
    }

    @Transactional
    public VerificationBadgeResponse completeDigiLockerCallback(String code, String state, String regHint) {
        if (state == null || state.isBlank()) {
            throw new BusinessRuleException("OAuth state parameter is required");
        }
        ConsentAuditLog consent = consentRepository.findByOauthStateAndRevokedFalse(state)
                .orElseThrow(() -> new BusinessRuleException("Invalid, expired, or already used DigiLocker consent state"));
        consent.consumeOauthState();

        BikeListing listing = consent.getListing();
        RcVerificationClient.VerifiedRcSnapshot rc = rcClient.fetchRcByAuthCode(
                code,
                listing.getId(),
                listing.getRegistrationState(),
                listing.getSeller().getFullName(),
                regHint
        );
        ChallanLookupClient.AggregatedVehicleCheck checks = challanClient.fetchVehicleChecks(
                rc.regNumber(),
                listing.getId(),
                true
        );

        String regEnc = piiEncryptionService.encrypt(rc.regNumber());
        String chassisEnc = piiEncryptionService.encrypt(rc.chassisNumber());
        String engineEnc = piiEncryptionService.encrypt(rc.engineNumber());
        String ownerEnc = piiEncryptionService.encrypt(rc.rcOwnerName());

        List<ChallanLookupClient.ChallanSnapshot> challanSnapshots = checks.challans() == null
                ? List.of()
                : checks.challans();
        int pendingCount = (int) challanSnapshots.stream()
                .filter(c -> "PENDING".equalsIgnoreCase(c.challanStatus()))
                .count();
        BigDecimal pendingTotal = challanSnapshots.stream()
                .filter(c -> "PENDING".equalsIgnoreCase(c.challanStatus()))
                .map(ChallanLookupClient.ChallanSnapshot::fineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Instant now = timeProvider.now();
        VehicleVerificationRecord record = verificationRepository.findByListingId(listing.getId())
                .map(existing -> {
                    existing.refreshSnapshot(
                            rc.sourceType(),
                            regEnc,
                            chassisEnc,
                            engineEnc,
                            ownerEnc,
                            checks.financerName(),
                            true,
                            checks.hypothecated(),
                            checks.blacklisted(),
                            checks.insuranceActive(),
                            checks.pucActive(),
                            pendingCount,
                            pendingTotal,
                            now
                    );
                    return existing;
                })
                .orElseGet(() -> new VehicleVerificationRecord(
                        listing,
                        rc.sourceType(),
                        regEnc,
                        chassisEnc,
                        engineEnc,
                        ownerEnc,
                        checks.financerName(),
                        true,
                        checks.hypothecated(),
                        checks.blacklisted(),
                        checks.insuranceActive(),
                        checks.pucActive(),
                        pendingCount,
                        pendingTotal,
                        now
                ));

        VehicleVerificationRecord saved = verificationRepository.save(record);
        challanRepository.deleteByVerificationId(saved.getId());
        challanRepository.flush();

        if (!challanSnapshots.isEmpty()) {
            List<ChallanRecord> entities = challanSnapshots.stream()
                    .map(c -> new ChallanRecord(
                            saved,
                            c.challanNumber(),
                            c.offenseSummary(),
                            c.fineAmount(),
                            c.challanStatus(),
                            c.issuedAt(),
                            now
                    ))
                    .toList();
            challanRepository.saveAll(entities);
        }

        listing.syncHypothecation(checks.hypothecated());
        return VerificationBadgeResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public VerificationBadgeResponse getPublicBadges(Long listingId) {
        if (!listingRepository.existsById(listingId)) {
            throw new ResourceNotFoundException("Listing not found: " + listingId);
        }
        return verificationRepository.findByListingId(listingId)
                .map(VerificationBadgeResponse::from)
                .orElseGet(() -> VerificationBadgeResponse.unverified(listingId));
    }

    @Transactional
    public void revokeVerification(Authentication auth, Long listingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        assertSellerOrAdmin(listing, caller);

        Instant now = timeProvider.now();
        List<ConsentAuditLog> activeConsents = consentRepository.findByListingIdAndRevokedFalse(listingId);
        for (ConsentAuditLog log : activeConsents) {
            log.revoke(now);
        }

        verificationRepository.findByListingId(listingId).ifPresent(record -> {
            challanRepository.deleteByVerificationId(record.getId());
            challanRepository.flush();
            verificationRepository.delete(record);
        });
    }

    @Transactional
    public MechanicVerificationDossierResponse getMechanicDossier(Authentication auth, Long bookingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = bookingRepository.findWithParticipantsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery booking not found: " + bookingId));

        dossierAccessGuard.assertCanAccessDossier(booking, caller);

        Long listingId = booking.getListing().getId();
        VehicleVerificationRecord record = verificationRepository.findByListingId(listingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No vehicle verification record found for listing " + listingId));

        accessLogRepository.save(new VerificationAccessLog(
                record,
                booking,
                caller,
                "ON_DELIVERY_CHASSIS_ENGINE_RC_CROSSCHECK",
                timeProvider.now()
        ));

        List<MechanicVerificationDossierResponse.ChallanDto> challans = challanRepository
                .findByVerificationIdOrderByIssuedAtDesc(record.getId())
                .stream()
                .map(MechanicVerificationDossierResponse.ChallanDto::from)
                .toList();

        return new MechanicVerificationDossierResponse(
                booking.getId(),
                listingId,
                piiEncryptionService.decrypt(record.getRegNumberEnc()),
                piiEncryptionService.decrypt(record.getChassisNumberEnc()),
                piiEncryptionService.decrypt(record.getEngineNumberEnc()),
                piiEncryptionService.decrypt(record.getRcOwnerNameEnc()),
                record.getFinancerName(),
                record.isRcVerified(),
                record.isHypothecated(),
                record.isBlacklisted(),
                record.isInsuranceActive(),
                record.isPucActive(),
                record.getPendingChallanCount(),
                record.getPendingChallanTotal(),
                record.getSourceType(),
                record.getFetchedAt(),
                challans
        );
    }

    private BikeListing findListingOrThrow(Long listingId) {
        return listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));
    }

    private void assertSellerOrAdmin(BikeListing listing, User caller) {
        boolean isOwner = listing.getSeller().getId().equals(caller.getId());
        if (!isOwner && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only the listing seller can manage vehicle verification consent");
        }
    }
}
