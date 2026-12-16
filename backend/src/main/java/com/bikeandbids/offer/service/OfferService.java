package com.bikeandbids.offer.service;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.repository.BikeListingRepository;
import com.bikeandbids.offer.dto.OfferDecisionRequest;
import com.bikeandbids.offer.dto.OfferResponse;
import com.bikeandbids.offer.dto.SubmitOfferRequest;
import com.bikeandbids.offer.model.Offer;
import com.bikeandbids.offer.model.OfferStatus;
import com.bikeandbids.offer.repository.OfferRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OfferService {

    private static final int DEFAULT_EXPIRY_HOURS = 48;

    private final AuthService authService;
    private final BikeListingRepository listingRepository;
    private final OfferRepository offerRepository;
    private final TimeProvider timeProvider;

    public OfferService(
            AuthService authService,
            BikeListingRepository listingRepository,
            OfferRepository offerRepository,
            TimeProvider timeProvider
    ) {
        this.authService = authService;
        this.listingRepository = listingRepository;
        this.offerRepository = offerRepository;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public OfferResponse submitOffer(Authentication auth, Long listingId, SubmitOfferRequest request) {
        User buyer = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));

        if (listing.getSaleType() != SaleType.FIXED_PRICE) {
            throw new BusinessRuleException("Offers are only supported for FIXED_PRICE listings");
        }
        if (listing.getStatus() != ListingStatus.LIVE) {
            throw new BusinessRuleException("Listing is not currently open for offers");
        }
        if (listing.getSeller().getId().equals(buyer.getId())) {
            throw new ForbiddenAccessException("Sellers cannot submit offers on their own listing");
        }

        int hours = request.expiresInHours() != null ? request.expiresInHours() : DEFAULT_EXPIRY_HOURS;
        Instant expiresAt = timeProvider.now().plus(hours, ChronoUnit.HOURS);

        Offer saved = offerRepository.save(new Offer(
                listing,
                buyer,
                request.offerAmount(),
                request.message(),
                expiresAt
        ));
        return OfferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> listOffersForListing(Authentication auth, Long listingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));

        boolean isSellerOrAdmin = listing.getSeller().getId().equals(caller.getId()) || caller.getRole() == Role.ADMIN;
        List<Offer> offers = isSellerOrAdmin
                ? offerRepository.findByListingIdOrderByCreatedAtDesc(listingId)
                : offerRepository.findByListingIdAndBuyerIdOrderByCreatedAtDesc(listingId, caller.getId());

        return offers.stream().map(OfferResponse::from).toList();
    }

    @Transactional
    public OfferResponse respondToOffer(Authentication auth, Long offerId, OfferDecisionRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        Offer offer = offerRepository.findWithDetailsById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found: " + offerId));

        BikeListing listing = offer.getListing();
        boolean isSellerOrAdmin = listing.getSeller().getId().equals(caller.getId()) || caller.getRole() == Role.ADMIN;
        boolean isBuyer = offer.getBuyer().getId().equals(caller.getId());

        if (offer.getStatus() != OfferStatus.PENDING && offer.getStatus() != OfferStatus.COUNTERED) {
            throw new BusinessRuleException("Offer is already finalized (status: " + offer.getStatus() + ")");
        }
        Instant now = timeProvider.now();
        if (!offer.getExpiresAt().isAfter(now)) {
            offer.updateDecision(OfferStatus.EXPIRED, null, null);
            throw new BusinessRuleException("Offer has expired");
        }

        switch (request.action()) {
            case ACCEPT -> {
                if (offer.getStatus() == OfferStatus.PENDING && !isSellerOrAdmin) {
                    throw new ForbiddenAccessException("Only the seller can accept an incoming offer");
                }
                if (offer.getStatus() == OfferStatus.COUNTERED && !isBuyer && caller.getRole() != Role.ADMIN) {
                    throw new ForbiddenAccessException("Only the buyer can accept a seller counter-offer");
                }
                if (listing.getStatus() != ListingStatus.LIVE) {
                    throw new BusinessRuleException("Listing is no longer LIVE");
                }
                offer.updateDecision(OfferStatus.ACCEPTED, null, request.note());
                listing.transitionStatus(ListingStatus.SOLD);

                List<Offer> others = offerRepository.findByListingIdOrderByCreatedAtDesc(listing.getId());
                for (Offer other : others) {
                    if (!other.getId().equals(offer.getId())
                            && (other.getStatus() == OfferStatus.PENDING || other.getStatus() == OfferStatus.COUNTERED)) {
                        other.updateDecision(OfferStatus.REJECTED, null, "Listing sold to another offer");
                    }
                }
            }
            case REJECT -> {
                if (!isSellerOrAdmin && !isBuyer) {
                    throw new ForbiddenAccessException("You cannot reject this offer");
                }
                offer.updateDecision(OfferStatus.REJECTED, null, request.note());
            }
            case COUNTER -> {
                if (!isSellerOrAdmin) {
                    throw new ForbiddenAccessException("Only the seller can counter an offer");
                }
                if (request.counterAmount() == null) {
                    throw new BusinessRuleException("counterAmount is required for COUNTER action");
                }
                offer.updateDecision(OfferStatus.COUNTERED, request.counterAmount(), request.note());
            }
        }

        return OfferResponse.from(offerRepository.save(offer));
    }

    @Transactional
    public OfferResponse withdrawOffer(Authentication auth, Long offerId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        Offer offer = offerRepository.findWithDetailsById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found: " + offerId));

        if (!offer.getBuyer().getId().equals(caller.getId()) && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only the buyer who submitted this offer can withdraw it");
        }
        if (offer.getStatus() != OfferStatus.PENDING && offer.getStatus() != OfferStatus.COUNTERED) {
            throw new BusinessRuleException("Offer cannot be withdrawn in status: " + offer.getStatus());
        }
        offer.updateDecision(OfferStatus.WITHDRAWN, null, null);
        return OfferResponse.from(offerRepository.save(offer));
    }
}
