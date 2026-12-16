package com.bikeandbids.listing.dto;

import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingMedia;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.MediaType;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ListingDetailResponse(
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
        String declaredFlaws,
        String modsSummary,
        BigDecimal askingPrice,
        ListingStatus status,
        SellerSummary seller,
        List<MediaItemDto> media,
        VerificationBadgeResponse verificationBadges,
        ListingSummaryResponse.AuctionSnapshot auction,
        List<CommentResponse> comments,
        Instant createdAt,
        Instant serverTimeUtc
) {
    public record SellerSummary(Long id, String fullName, String city, boolean verified) {
    }

    public record MediaItemDto(Long id, MediaType mediaType, String url, int sortOrder) {
        public static MediaItemDto from(ListingMedia media) {
            return new MediaItemDto(media.getId(), media.getMediaType(), media.getUrl(), media.getSortOrder());
        }
    }

    public static ListingDetailResponse from(
            BikeListing listing,
            List<ListingMedia> media,
            VerificationBadgeResponse badges,
            ListingSummaryResponse.AuctionSnapshot auction,
            List<CommentResponse> comments,
            Instant serverTimeUtc
    ) {
        SellerSummary seller = new SellerSummary(
                listing.getSeller().getId(),
                listing.getSeller().getFullName(),
                listing.getSeller().getCity(),
                listing.getSeller().isVerified()
        );
        return new ListingDetailResponse(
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
                listing.getDeclaredFlaws(),
                listing.getModsSummary(),
                listing.getAskingPrice(),
                listing.getStatus(),
                seller,
                media.stream().map(MediaItemDto::from).toList(),
                badges,
                auction,
                comments,
                listing.getCreatedAt(),
                serverTimeUtc
        );
    }
}
