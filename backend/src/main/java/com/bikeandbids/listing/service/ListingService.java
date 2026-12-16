package com.bikeandbids.listing.service;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.dto.PagedResponse;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.listing.dto.AddListingMediaRequest;
import com.bikeandbids.listing.dto.CommentResponse;
import com.bikeandbids.listing.dto.CreateCommentRequest;
import com.bikeandbids.listing.dto.CreateListingRequest;
import com.bikeandbids.listing.dto.ListingDetailResponse;
import com.bikeandbids.listing.dto.ListingSummaryResponse;
import com.bikeandbids.listing.dto.UpdateListingRequest;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingComment;
import com.bikeandbids.listing.model.ListingMedia;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.repository.BikeListingRepository;
import com.bikeandbids.listing.repository.ListingCommentRepository;
import com.bikeandbids.listing.repository.ListingMediaRepository;
import com.bikeandbids.vehiclehistory.dto.VerificationBadgeResponse;
import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import com.bikeandbids.vehiclehistory.repository.VehicleVerificationRecordRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListingService {

    private final AuthService authService;
    private final BikeListingRepository listingRepository;
    private final ListingMediaRepository mediaRepository;
    private final ListingCommentRepository commentRepository;
    private final VehicleVerificationRecordRepository verificationRepository;
    private final AuctionRepository auctionRepository;
    private final TimeProvider timeProvider;

    public ListingService(
            AuthService authService,
            BikeListingRepository listingRepository,
            ListingMediaRepository mediaRepository,
            ListingCommentRepository commentRepository,
            VehicleVerificationRecordRepository verificationRepository,
            AuctionRepository auctionRepository,
            TimeProvider timeProvider
    ) {
        this.authService = authService;
        this.listingRepository = listingRepository;
        this.mediaRepository = mediaRepository;
        this.commentRepository = commentRepository;
        this.verificationRepository = verificationRepository;
        this.auctionRepository = auctionRepository;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public ListingDetailResponse createListing(Authentication auth, CreateListingRequest request) {
        User seller = authService.resolveOrSyncCurrentUser(auth);
        if (seller.getRole() != Role.SELLER && seller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only SELLER accounts can create bike listings");
        }
        ListingStatus initialStatus = (request.publishImmediately() && request.saleType() == SaleType.FIXED_PRICE)
                ? ListingStatus.LIVE
                : ListingStatus.DRAFT;

        BikeListing listing = new BikeListing(
                seller,
                request.saleType(),
                request.brand().trim(),
                request.model().trim(),
                request.variant() != null ? request.variant().trim() : null,
                request.modelYear(),
                request.displacementCc(),
                request.odometerKm(),
                request.ownerCount(),
                request.city().trim(),
                request.registrationState().trim().toUpperCase(Locale.ROOT),
                request.hasHypothecation(),
                request.declaredFlaws(),
                request.modsSummary(),
                request.askingPrice(),
                initialStatus
        );
        BikeListing saved = listingRepository.save(listing);
        return buildDetailResponse(saved);
    }

    @Transactional
    public ListingDetailResponse updateListing(Authentication auth, Long listingId, UpdateListingRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        assertOwnerOrAdmin(listing, caller);

        if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.CLOSED) {
            throw new BusinessRuleException("Closed or sold listings cannot be modified");
        }
        listing.updateDetails(
                request.variant() != null ? request.variant().trim() : null,
                request.odometerKm(),
                request.city().trim(),
                request.hasHypothecation(),
                request.declaredFlaws(),
                request.modsSummary(),
                request.askingPrice()
        );
        return buildDetailResponse(listingRepository.save(listing));
    }

    @Transactional
    public ListingDetailResponse publishListing(Authentication auth, Long listingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        assertOwnerOrAdmin(listing, caller);

        if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.CLOSED) {
            throw new BusinessRuleException("Sold or closed listings cannot be published");
        }
        if (listing.getSaleType() == SaleType.AUCTION && auctionRepository.findByListingId(listingId).isEmpty()) {
            throw new BusinessRuleException("Configure an auction schedule before publishing an AUCTION listing");
        }
        listing.transitionStatus(ListingStatus.LIVE);
        return buildDetailResponse(listingRepository.save(listing));
    }

    @Transactional
    public ListingDetailResponse.MediaItemDto addMedia(Authentication auth, Long listingId, AddListingMediaRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        assertOwnerOrAdmin(listing, caller);

        ListingMedia saved = mediaRepository.save(new ListingMedia(
                listing,
                request.mediaType(),
                request.url().trim(),
                request.sortOrder(),
                timeProvider.now()
        ));
        return ListingDetailResponse.MediaItemDto.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ListingSummaryResponse> searchListings(
            ListingStatus status,
            SaleType saleType,
            String city,
            String brand,
            Integer minCc,
            Integer maxCc,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String q,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        String safeSortField = switch (sortBy == null ? "createdAt" : sortBy) {
            case "askingPrice", "modelYear", "odometerKm", "displacementCc", "createdAt" -> sortBy;
            default -> "createdAt";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(direction, safeSortField));

        Page<BikeListing> pageResult = listingRepository.findAll(
                ListingSearchSpec.filter(status, saleType, city, brand, minCc, maxCc, minPrice, maxPrice, q),
                pageable
        );

        List<Long> ids = pageResult.getContent().stream().map(BikeListing::getId).toList();
        Map<Long, VehicleVerificationRecord> verificationMap = ids.isEmpty()
                ? Map.of()
                : verificationRepository.findByListingIdIn(ids).stream()
                        .collect(Collectors.toMap(v -> v.getListing().getId(), Function.identity()));
        Map<Long, Auction> auctionMap = ids.isEmpty()
                ? Map.of()
                : auctionRepository.findByListingIdIn(ids).stream()
                        .collect(Collectors.toMap(a -> a.getListing().getId(), Function.identity()));

        Page<ListingSummaryResponse> mapped = pageResult.map(listing -> {
            List<ListingMedia> media = mediaRepository.findByListingIdOrderBySortOrderAscIdAsc(listing.getId());
            String coverUrl = media.isEmpty() ? null : media.getFirst().getUrl();
            VehicleVerificationRecord verification = verificationMap.get(listing.getId());
            VerificationBadgeResponse badges = verification != null
                    ? VerificationBadgeResponse.from(verification)
                    : VerificationBadgeResponse.unverified(listing.getId());
            return ListingSummaryResponse.from(listing, coverUrl, badges, auctionMap.get(listing.getId()));
        });
        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public List<ListingSummaryResponse> getMyListings(Authentication auth) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        List<BikeListing> listings = listingRepository.findBySellerIdOrderByCreatedAtDesc(caller.getId());
        return listings.stream().map(listing -> {
            List<ListingMedia> media = mediaRepository.findByListingIdOrderBySortOrderAscIdAsc(listing.getId());
            String coverUrl = media.isEmpty() ? null : media.getFirst().getUrl();
            VerificationBadgeResponse badges = verificationRepository.findByListingId(listing.getId())
                    .map(VerificationBadgeResponse::from)
                    .orElseGet(() -> VerificationBadgeResponse.unverified(listing.getId()));
            Auction auction = auctionRepository.findByListingId(listing.getId()).orElse(null);
            return ListingSummaryResponse.from(listing, coverUrl, badges, auction);
        }).toList();
    }

    @Transactional(readOnly = true)
    public ListingDetailResponse getListingDetail(Long listingId) {
        BikeListing listing = findListingOrThrow(listingId);
        return buildDetailResponse(listing);
    }

    @Transactional
    public CommentResponse addComment(Authentication auth, Long listingId, CreateCommentRequest request) {
        User author = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = findListingOrThrow(listingId);
        ListingComment parent = null;
        if (request.parentId() != null) {
            parent = commentRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found: " + request.parentId()));
            if (!parent.getListing().getId().equals(listingId)) {
                throw new BusinessRuleException("Parent comment does not belong to this listing");
            }
        }
        ListingComment saved = commentRepository.save(new ListingComment(listing, author, parent, request.body().trim()));
        return CommentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(Long listingId) {
        if (!listingRepository.existsById(listingId)) {
            throw new ResourceNotFoundException("Listing not found: " + listingId);
        }
        return commentRepository.findByListingIdOrderByCreatedAtAsc(listingId)
                .stream()
                .map(CommentResponse::from)
                .toList();
    }

    private ListingDetailResponse buildDetailResponse(BikeListing listing) {
        List<ListingMedia> media = mediaRepository.findByListingIdOrderBySortOrderAscIdAsc(listing.getId());
        VerificationBadgeResponse badges = verificationRepository.findByListingId(listing.getId())
                .map(VerificationBadgeResponse::from)
                .orElseGet(() -> VerificationBadgeResponse.unverified(listing.getId()));
        ListingSummaryResponse.AuctionSnapshot auction = auctionRepository.findByListingId(listing.getId())
                .map(ListingSummaryResponse.AuctionSnapshot::from)
                .orElse(null);
        List<CommentResponse> comments = commentRepository.findByListingIdOrderByCreatedAtAsc(listing.getId())
                .stream()
                .map(CommentResponse::from)
                .toList();
        return ListingDetailResponse.from(listing, media, badges, auction, comments, timeProvider.now());
    }

    private BikeListing findListingOrThrow(Long listingId) {
        return listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));
    }

    private void assertOwnerOrAdmin(BikeListing listing, User caller) {
        if (!listing.getSeller().getId().equals(caller.getId()) && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("You do not own this listing");
        }
    }
}
