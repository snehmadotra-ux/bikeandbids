package com.bikeandbids.listing.dto;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import java.math.BigDecimal;
import java.time.Instant;

public record ListingSummaryResponse(
        Long id,
        SaleType saleType,
        String brand,
        String model,
        String variant,
        int modelYear,
        int displacementCc,
        int odometerKm,
        int ownerCount,
        String city,
        String registrationState,
        boolean hasHypothecation,
        BigDecimal askingPrice,
        ListingStatus status,
        String coverImageUrl,
        VerificationBadgeResponse verificationBadges,
        AuctionSnapshot auction,
        Instant createdAt
) {
    public record AuctionSnapshot(
            Long auctionId,
            AuctionStatus status,
            BigDecimal startingPrice,
            BigDecimal currentHighBid,
            Instant endsAt
    ) {
        public static AuctionSnapshot from(Auction auction) {
            if (auction == null) {
                return null;
            }
            return new AuctionSnapshot(
                    auction.getId(),
                    auction.getStatus(),
                    auction.getStartingPrice(),
                    auction.getCurrentHighBid(),
                    auction.getEndsAt()
            );
        }
    }

    public static ListingSummaryResponse from(
            BikeListing listing,
            String coverImageUrl,
            VerificationBadgeResponse badges,
            Auction auction
    ) {
        return new ListingSummaryResponse(
                listing.getId(),
                listing.getSaleType(),
                listing.getBrand(),
                listing.getModel(),
                listing.getVariant(),
                listing.getModelYear(),
                listing.getDisplacementCc(),
                listing.getOdometerKm(),
                listing.getOwnerCount(),
                listing.getCity(),
                listing.getRegistrationState(),
                listing.isHasHypothecation(),
                listing.getAskingPrice(),
                listing.getStatus(),
                coverImageUrl,
                badges,
                AuctionSnapshot.from(auction),
                listing.getCreatedAt()
        );
    }
}
