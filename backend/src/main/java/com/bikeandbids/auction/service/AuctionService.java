package com.bikeandbids.auction.service;

import com.bikeandbids.auction.dto.AuctionResponse;
import com.bikeandbids.auction.dto.BidResponse;
import com.bikeandbids.auction.dto.CreateAuctionRequest;
import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auction.repository.BidRepository;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ConflictException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.repository.BikeListingRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuctionService {

    private static final BigDecimal DEFAULT_MIN_INCREMENT = new BigDecimal("1000.00");

    private final AuthService authService;
    private final BikeListingRepository listingRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final TimeProvider timeProvider;

    public AuctionService(
            AuthService authService,
            BikeListingRepository listingRepository,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            TimeProvider timeProvider
    ) {
        this.authService = authService;
        this.listingRepository = listingRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public AuctionResponse createAuction(Authentication auth, Long listingId, CreateAuctionRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));

        if (!listing.getSeller().getId().equals(caller.getId()) && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only the listing seller can configure its auction");
        }
        if (listing.getSaleType() != SaleType.AUCTION) {
            throw new BusinessRuleException("Auctions can only be created for AUCTION listings");
        }
        if (auctionRepository.findByListingId(listingId).isPresent()) {
            throw new ConflictException("An auction already exists for listing " + listingId);
        }

        Instant now = timeProvider.now();
        Instant startsAt = request.startsAt() != null ? request.startsAt() : now;
        Instant endsAt = request.endsAt();
        if (!endsAt.isAfter(startsAt)) {
            throw new BusinessRuleException("Auction endsAt must be after startsAt");
        }
        if (!endsAt.isAfter(now)) {
            throw new BusinessRuleException("Auction endsAt must be in the future");
        }
        if (request.reservePrice() != null && request.reservePrice().compareTo(request.startingPrice()) < 0) {
            throw new BusinessRuleException("Reserve price cannot be lower than starting price");
        }

        BigDecimal minIncrement = request.minIncrement() != null ? request.minIncrement() : DEFAULT_MIN_INCREMENT;
        AuctionStatus initialStatus = !startsAt.isAfter(now) ? AuctionStatus.LIVE : AuctionStatus.SCHEDULED;
        if (initialStatus == AuctionStatus.LIVE && listing.getStatus() != ListingStatus.SOLD) {
            listing.transitionStatus(ListingStatus.LIVE);
        }

        Auction saved = auctionRepository.save(new Auction(
                listing,
                request.startingPrice(),
                request.reservePrice(),
                minIncrement,
                startsAt,
                endsAt,
                initialStatus
        ));
        return AuctionResponse.from(saved, 0L, now);
    }

    @Transactional(readOnly = true)
    public AuctionResponse getAuction(Long auctionId) {
        Auction auction = auctionRepository.findWithDetailsById(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));
        long bidCount = bidRepository.countByAuctionId(auctionId);
        return AuctionResponse.from(auction, bidCount, timeProvider.now());
    }

    @Transactional(readOnly = true)
    public AuctionResponse getAuctionByListing(Long listingId) {
        Auction auction = auctionRepository.findByListingId(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found for listing: " + listingId));
        long bidCount = bidRepository.countByAuctionId(auction.getId());
        return AuctionResponse.from(auction, bidCount, timeProvider.now());
    }

    @Transactional(readOnly = true)
    public List<BidResponse> getBidHistory(Long auctionId) {
        if (!auctionRepository.existsById(auctionId)) {
            throw new ResourceNotFoundException("Auction not found: " + auctionId);
        }
        Instant now = timeProvider.now();
        return bidRepository.findByAuctionIdOrderByAmountDescPlacedAtAsc(auctionId)
                .stream()
                .map(bid -> BidResponse.from(bid, now))
                .toList();
    }

    @Transactional
    public void activateScheduledAuction(Long auctionId) {
        auctionRepository.findByIdForUpdate(auctionId).ifPresent(auction -> {
            Instant now = timeProvider.now();
            if (auction.getStatus() == AuctionStatus.SCHEDULED && !auction.getStartsAt().isAfter(now)) {
                auction.transitionStatus(AuctionStatus.LIVE);
                auction.getListing().transitionStatus(ListingStatus.LIVE);
            }
        });
    }

    @Transactional
    public void settleExpiredAuction(Long auctionId) {
        auctionRepository.findByIdForUpdate(auctionId).ifPresent(auction -> {
            Instant now = timeProvider.now();
            if (auction.getStatus() != AuctionStatus.LIVE || auction.getEndsAt().isAfter(now)) {
                return;
            }
            boolean hasWinningBid = auction.getCurrentHighBid() != null && auction.getHighBidder() != null;
            boolean reserveMet = auction.getReservePrice() == null
                    || (hasWinningBid && auction.getCurrentHighBid().compareTo(auction.getReservePrice()) >= 0);

            if (hasWinningBid && reserveMet) {
                auction.transitionStatus(AuctionStatus.ENDED_SOLD);
                auction.getListing().transitionStatus(ListingStatus.SOLD);
            } else {
                auction.transitionStatus(AuctionStatus.ENDED_NO_SALE);
                auction.getListing().transitionStatus(ListingStatus.CLOSED);
            }
        });
    }
}
