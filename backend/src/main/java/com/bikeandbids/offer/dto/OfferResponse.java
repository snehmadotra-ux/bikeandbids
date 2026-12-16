package com.bikeandbids.offer.dto;

import com.bikeandbids.offer.model.Offer;
import com.bikeandbids.offer.model.OfferStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record OfferResponse(
        Long id,
        Long listingId,
        Long buyerId,
        String buyerName,
        BigDecimal offerAmount,
        String message,
        OfferStatus status,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static OfferResponse from(Offer offer) {
        return new OfferResponse(
                offer.getId(),
                offer.getListing().getId(),
                offer.getBuyer().getId(),
                offer.getBuyer().getFullName(),
                offer.getOfferAmount(),
                offer.getMessage(),
                offer.getStatus(),
                offer.getExpiresAt(),
                offer.getCreatedAt(),
                offer.getUpdatedAt()
        );
    }
}
