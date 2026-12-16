package com.bikeandbids.auction.dto;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AuctionResponse(
        Long id,
        Long listingId,
        AuctionStatus status,
        BigDecimal startingPrice,
        boolean reserveMet,
        BigDecimal currentHighBid,
        Long highBidderId,
        String highBidderName,
        BigDecimal minIncrement,
        BigDecimal nextMinimumBid,
        Instant startsAt,
        Instant endsAt,
        Instant originalEndsAt,
        int extensionCount,
        long bidCount,
        Instant serverTimeUtc
) {
    public static AuctionResponse from(Auction auction, long bidCount, Instant serverTimeUtc) {
        boolean reserveMet = auction.getReservePrice() == null
                || (auction.getCurrentHighBid() != null
                && auction.getCurrentHighBid().compareTo(auction.getReservePrice()) >= 0);
        Long highBidderId = auction.getHighBidder() != null
                ? auction.getHighBidder().getId()
                : null;
        String highBidderName = auction.getHighBidder() != null
                ? auction.getHighBidder().getFullName()
                : null;
        return new AuctionResponse(
                auction.getId(),
                auction.getListing().getId(),
                auction.getStatus(),
                auction.getStartingPrice(),
                reserveMet,
                auction.getCurrentHighBid(),
                highBidderId,
                highBidderName,
                auction.getMinIncrement(),
                auction.nextMinimumBid(),
                auction.getStartsAt(),
                auction.getEndsAt(),
                auction.getOriginalEndsAt(),
                auction.getExtensionCount(),
                bidCount,
                serverTimeUtc
        );
    }
}
