package com.bikeandbids.auction.event;

import java.math.BigDecimal;
import java.time.Instant;

public record BidPlacedEvent(
        Long auctionId,
        Long bidId,
        Long bidderId,
        String bidderName,
        BigDecimal amount,
        BigDecimal nextMinimumBid,
        boolean reserveMet,
        Instant placedAt,
        Instant endsAt,
        int extensionCount,
        boolean softCloseExtended,
        Instant serverTimeUtc
) {
}
