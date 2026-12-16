package com.bikeandbids.auction.service;

import com.bikeandbids.auction.dto.BidResponse;
import com.bikeandbids.auction.event.BidPlacedEvent;
import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.auction.model.Bid;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auction.repository.BidRepository;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.util.TimeProvider;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BidService {

    private final AuthService authService;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final TimeProvider timeProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final long softCloseWindowSeconds;
    private final long softCloseExtensionSeconds;

    public BidService(
            AuthService authService,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            TimeProvider timeProvider,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.auction.soft-close-window-seconds:120}") long softCloseWindowSeconds,
            @Value("${app.auction.soft-close-extension-seconds:120}") long softCloseExtensionSeconds
    ) {
        this.authService = authService;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.timeProvider = timeProvider;
        this.eventPublisher = eventPublisher;
        this.softCloseWindowSeconds = softCloseWindowSeconds;
        this.softCloseExtensionSeconds = softCloseExtensionSeconds;
    }

    @Transactional
    public BidResponse placeBid(Authentication auth, Long auctionId, BigDecimal amount) {
        User bidder = authService.resolveOrSyncCurrentUser(auth);
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));

        Instant now = timeProvider.now();
        if (auction.getStatus() == AuctionStatus.SCHEDULED && !auction.getStartsAt().isAfter(now)) {
            auction.transitionStatus(AuctionStatus.LIVE);
        }
        if (auction.getStatus() != AuctionStatus.LIVE) {
            throw new BusinessRuleException("Auction is not currently LIVE (status: " + auction.getStatus() + ")");
        }
        if (!now.isBefore(auction.getEndsAt())) {
            throw new BusinessRuleException("Auction bidding window has already ended");
        }
        if (auction.getListing().getSeller().getId().equals(bidder.getId())) {
            throw new ForbiddenAccessException("Sellers cannot bid on their own listing");
        }

        BigDecimal minRequired = auction.nextMinimumBid();
        if (amount.compareTo(minRequired) < 0) {
            throw new BusinessRuleException("Bid amount must be at least " + minRequired);
        }

        boolean softCloseExtended = false;
        Instant softCloseThreshold = auction.getEndsAt().minusSeconds(softCloseWindowSeconds);
        if (!now.isBefore(softCloseThreshold)) {
            Instant extendedEndsAt = now.plusSeconds(softCloseExtensionSeconds);
            if (extendedEndsAt.isAfter(auction.getEndsAt())) {
                auction.extendEndsAt(extendedEndsAt);
                softCloseExtended = true;
            }
        }

        bidRepository.clearWinningFlags(auctionId);
        Bid savedBid = bidRepository.save(new Bid(auction, bidder, amount, now, true));
        auction.recordWinningBid(bidder, amount);
        auctionRepository.save(auction);

        boolean reserveMet = auction.getReservePrice() == null
                || amount.compareTo(auction.getReservePrice()) >= 0;

        eventPublisher.publishEvent(new BidPlacedEvent(
                auction.getId(),
                savedBid.getId(),
                bidder.getId(),
                bidder.getFullName(),
                amount,
                auction.nextMinimumBid(),
                reserveMet,
                now,
                auction.getEndsAt(),
                auction.getExtensionCount(),
                softCloseExtended,
                now
        ));

        return BidResponse.from(savedBid, now);
    }
}
