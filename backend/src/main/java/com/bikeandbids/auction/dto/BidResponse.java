package com.bikeandbids.auction.dto;

import com.bikeandbids.auction.model.Bid;
import java.math.BigDecimal;
import java.time.Instant;

public record BidResponse(
        Long id,
        Long auctionId,
        Long bidderId,
        String bidderName,
        BigDecimal amount,
        Instant placedAt,
        boolean winning,
        Instant serverTimeUtc
) {
    public static BidResponse from(Bid bid, Instant serverTimeUtc) {
        return new BidResponse(
                bid.getId(),
                bid.getAuction().getId(),
                bid.getBidder().getId(),
                bid.getBidder().getFullName(),
                bid.getAmount(),
                bid.getPlacedAt(),
                bid.isWinning(),
                serverTimeUtc
        );
    }
}
