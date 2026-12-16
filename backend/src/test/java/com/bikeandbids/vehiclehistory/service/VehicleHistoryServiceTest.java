package com.bikeandbids.vehiclehistory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.security.PiiEncryptionService;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.model.MechanicProfile;
import com.bikeandbids.inspection.repository.DeliveryBookingRepository;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.repository.BikeListingRepository;
import com.bikeandbids.vehiclehistory.client.MockVehicleDataClient;
import com.bikeandbids.vehiclehistory.dto.MechanicVerificationDossierResponse;
import com.bikeandbids.vehiclehistory.dto.StartVerificationRequest;
import com.bikeandbids.vehiclehistory.dto.StartVerificationResponse;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import com.bikeandbids.vehiclehistory.model.ConsentAuditLog;
import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import com.bikeandbids.vehiclehistory.model.VerificationAccessLog;
import com.bikeandbids.vehiclehistory.repository.ChallanRecordRepository;
import com.bikeandbids.vehiclehistory.repository.ConsentAuditLogRepository;
import com.bikeandbids.vehiclehistory.repository.VehicleVerificationRecordRepository;
import com.bikeandbids.vehiclehistory.repository.VerificationAccessLogRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VehicleHistoryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T15:00:00Z");

    @Mock
    private AuthService authService;
    @Mock
    private BikeListingRepository listingRepository;
    @Mock
    private DeliveryBookingRepository bookingRepository;
    @Mock
    private VehicleVerificationRecordRepository verificationRepository;
    @Mock
    private ChallanRecordRepository challanRepository;
    @Mock
    private ConsentAuditLogRepository consentRepository;
    @Mock
    private VerificationAccessLogRepository accessLogRepository;
    @Mock
    private PiiEncryptionService piiEncryptionService;

    private VehicleHistoryService service;

    @BeforeEach
    void setUp() {
        TimeProvider clock = new TimeProvider(Clock.fixed(NOW, ZoneOffset.UTC));
        MockVehicleDataClient mockClient = new MockVehicleDataClient(clock);
        service = new VehicleHistoryService(
                authService,
                listingRepository,
                bookingRepository,
                verificationRepository,
                challanRepository,
                consentRepository,
                accessLogRepository,
                mockClient,
                mockClient,
                piiEncryptionService,
                new MechanicDossierAccessGuard(),
                clock
        );
    }

    @Test
    void encryptsRcPiiOnCallbackAndLogsMechanicAccessOnDossierRead() {
        User seller = user(1L, "Kabir Deshmukh", Role.SELLER);
        User buyer = user(2L, "Aarav Kulkarni", Role.BUYER);
        User mechanic = user(3L, "Vikram Joshi", Role.MECHANIC);

        BikeListing listing = new BikeListing(
                seller, SaleType.FIXED_PRICE, "Yamaha", "R15 V4", "M",
                2024, 155, 3200, 1, "Pune", "MH", false, null, null,
                new BigDecimal("172000.00"), ListingStatus.LIVE
        );
        ReflectionTestUtils.setField(listing, "id", 12L);

        Authentication sellerAuth = dummyAuth("kc-seller");
        when(authService.resolveOrSyncCurrentUser(sellerAuth)).thenReturn(seller);
        when(listingRepository.findById(12L)).thenReturn(Optional.of(listing));
        when(consentRepository.save(any(ConsentAuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        StartVerificationResponse start = service.startDigiLockerConsent(
                sellerAuth, 12L, new StartVerificationRequest(true, "Inspect"), "http://localhost:8080/api/v1/auth/digilocker/callback");

        ConsentAuditLog savedConsent = new ConsentAuditLog(
                seller, listing, "DIGILOCKER_API_SETU", "Inspect", "RC_AND_ECHALLAN_READ", start.oauthState(), NOW);
        when(consentRepository.findByOauthStateAndRevokedFalse(start.oauthState())).thenReturn(Optional.of(savedConsent));
        when(verificationRepository.findByListingId(12L)).thenReturn(Optional.empty());
        when(piiEncryptionService.encrypt(any())).thenAnswer(inv -> "vault:v1:" + inv.getArgument(0, String.class));
        when(verificationRepository.save(any(VehicleVerificationRecord.class))).thenAnswer(inv -> {
            VehicleVerificationRecord r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 88L);
            return r;
        });

        VerificationBadgeResponse badges = service.completeDigiLockerCallback("mock-code", start.oauthState(), "MH12XY4321");

        assertThat(badges.rcVerified()).isTrue();
        assertThat(badges.pendingChallanCount()).isEqualTo(1);
        assertThat(savedConsent.getOauthState()).isNull();
        verify(challanRepository).saveAll(anyList());

        DeliveryBooking booking = new DeliveryBooking(
                listing, buyer, seller, new BigDecimal("170000.00"),
                new BigDecimal("499.00"), "Pune Hub", NOW.plusSeconds(7200)
        );
        ReflectionTestUtils.setField(booking, "id", 99L);
        booking.assignMechanic(new MechanicProfile(mechanic, "Pune", "Sports"));

        VehicleVerificationRecord encryptedRecord = new VehicleVerificationRecord(
                listing, "MOCK_DIGILOCKER_MORTH",
                "vault:v1:MH12XY4321", "vault:v1:MD2A11CY8P1000012", "vault:v1:JEXCPB2000012", "vault:v1:Kabir Deshmukh",
                null, true, false, false, true, true, 1, new BigDecimal("1000.00"), NOW
        );
        ReflectionTestUtils.setField(encryptedRecord, "id", 88L);

        Authentication mechAuth = dummyAuth("kc-mech");
        when(authService.resolveOrSyncCurrentUser(mechAuth)).thenReturn(mechanic);
        when(bookingRepository.findWithParticipantsById(99L)).thenReturn(Optional.of(booking));
        when(verificationRepository.findByListingId(12L)).thenReturn(Optional.of(encryptedRecord));
        when(challanRepository.findByVerificationIdOrderByIssuedAtDesc(88L)).thenReturn(List.of());
        when(piiEncryptionService.decrypt(any())).thenAnswer(inv -> inv.getArgument(0, String.class).replace("vault:v1:", ""));

        MechanicVerificationDossierResponse dossier = service.getMechanicDossier(mechAuth, 99L);

        assertThat(dossier.regNumber()).isEqualTo("MH12XY4321");
        assertThat(dossier.chassisNumber()).isEqualTo("MD2A11CY8P1000012");
        assertThat(dossier.rcOwnerName()).isEqualTo("Kabir Deshmukh");
        verify(accessLogRepository).save(any(VerificationAccessLog.class));
    }

    private User user(Long id, String name, Role role) {
        User u = new User("sub-" + id, name, "u" + id + "@bike.in", null, role, "Pune", true);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Authentication dummyAuth(String sub) {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject(sub)
                .issuedAt(NOW.minusSeconds(60))
                .expiresAt(NOW.plusSeconds(300))
                .build();
        return new JwtAuthenticationToken(jwt);
    }
}
