package com.bikeandbids.auction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bikeandbids.auction.dto.BidResponse;
import com.bikeandbids.auction.event.BidPlacedEvent;
import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.auction.model.Bid;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auction.repository.BidRepository;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BidServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T15:00:00Z");

    @Mock
    private AuthService authService;
    @Mock
    private AuctionRepository auctionRepository;
    @Mock
    private BidRepository bidRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Test
    void extendsAuctionEndTimeOnLastMinuteSoftCloseBid() {
        TimeProvider clock = new TimeProvider(Clock.fixed(NOW, ZoneOffset.UTC));
        BidService bidService = new BidService(
                authService, auctionRepository, bidRepository, clock, eventPublisher, 120, 120);

        User seller = user(1L, "Seller", Role.SELLER);
        User buyer = user(2L, "Buyer", Role.BUYER);
        BikeListing listing = listing(10L, seller);
        Auction auction = new Auction(
                listing,
                new BigDecimal("150000.00"),
                new BigDecimal("175000.00"),
                new BigDecimal("2000.00"),
                NOW.minusSeconds(3600),
                NOW.plusSeconds(45), // inside final 2 minutes
                AuctionStatus.LIVE
        );
        ReflectionTestUtils.setField(auction, "id", 100L);

        Authentication auth = dummyAuth("kc-buyer");
        when(authService.resolveOrSyncCurrentUser(auth)).thenReturn(buyer);
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(auction));
        when(bidRepository.save(any(Bid.class))).thenAnswer(inv -> {
            Bid b = inv.getArgument(0);
            ReflectionTestUtils.setField(b, "id", 501L);
            return b;
        });
        when(auctionRepository.save(any(Auction.class))).thenAnswer(inv -> inv.getArgument(0));

        BidResponse response = bidService.placeBid(auth, 100L, new BigDecimal("155000.00"));

        assertThat(response.amount()).isEqualByComparingTo("155000.00");
        assertThat(auction.getExtensionCount()).isEqualTo(1);
        assertThat(auction.getEndsAt()).isEqualTo(NOW.plusSeconds(120));

        ArgumentCaptor<BidPlacedEvent> eventCaptor = ArgumentCaptor.forClass(BidPlacedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().softCloseExtended()).isTrue();
        assertThat(eventCaptor.getValue().nextMinimumBid()).isEqualByComparingTo("157000.00");
    }

    @Test
    void rejectsSellerBiddingOnOwnListingAndLowBids() {
        TimeProvider clock = new TimeProvider(Clock.fixed(NOW, ZoneOffset.UTC));
        BidService bidService = new BidService(
                authService, auctionRepository, bidRepository, clock, eventPublisher, 120, 120);

        User seller = user(1L, "Seller", Role.SELLER);
        User buyer = user(2L, "Buyer", Role.BUYER);
        BikeListing listing = listing(10L, seller);
        Auction auction = new Auction(
                listing,
                new BigDecimal("100000.00"),
                null,
                new BigDecimal("2500.00"),
                NOW.minusSeconds(600),
                NOW.plusSeconds(3600),
                AuctionStatus.LIVE
        );
        ReflectionTestUtils.setField(auction, "id", 101L);
        auction.recordWinningBid(buyer, new BigDecimal("105000.00"));

        Authentication sellerAuth = dummyAuth("kc-seller");
        when(authService.resolveOrSyncCurrentUser(sellerAuth)).thenReturn(seller);
        when(auctionRepository.findByIdForUpdate(101L)).thenReturn(Optional.of(auction));

        assertThatThrownBy(() -> bidService.placeBid(sellerAuth, 101L, new BigDecimal("110000.00")))
                .isInstanceOf(ForbiddenAccessException.class);

        Authentication buyerAuth = dummyAuth("kc-buyer");
        when(authService.resolveOrSyncCurrentUser(buyerAuth)).thenReturn(buyer);

        assertThatThrownBy(() -> bidService.placeBid(buyerAuth, 101L, new BigDecimal("106000.00")))
                .isInstanceOf(BusinessRuleException.class);
    }

    private User user(Long id, String name, Role role) {
        User u = new User("sub-" + id, name, name.toLowerCase() + "@bike.in", null, role, "Pune", true);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private BikeListing listing(Long id, User seller) {
        BikeListing l = new BikeListing(
                seller, SaleType.AUCTION, "KTM", "Duke 390", "Gen 3",
                2024, 399, 4200, 1, "Pune", "MH", false, null, null,
                new BigDecimal("265000.00"), ListingStatus.LIVE
        );
        ReflectionTestUtils.setField(l, "id", id);
        return l;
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
