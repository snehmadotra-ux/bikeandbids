package com.bikeandbids.listing.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.common.dto.PagedResponse;
import com.bikeandbids.listing.dto.AddListingMediaRequest;
import com.bikeandbids.listing.dto.CreateListingRequest;
import com.bikeandbids.listing.dto.ListingDetailResponse;
import com.bikeandbids.listing.dto.ListingSummaryResponse;
import com.bikeandbids.listing.dto.UpdateListingRequest;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.service.ListingService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/listings")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<ListingSummaryResponse>> search(
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(required = false) SaleType saleType,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Integer minCc,
            @RequestParam(required = false) Integer maxCc,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ApiResponse.ok(listingService.searchListings(
                status, saleType, city, brand, minCc, maxCc, minPrice, maxPrice, q, page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<List<ListingSummaryResponse>> myListings(Authentication authentication) {
        return ApiResponse.ok(listingService.getMyListings(authentication));
    }

    @GetMapping("/{listingId}")
    public ApiResponse<ListingDetailResponse> detail(@PathVariable Long listingId) {
        return ApiResponse.ok(listingService.getListingDetail(listingId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<ListingDetailResponse> create(
            Authentication authentication,
            @Valid @RequestBody CreateListingRequest request
    ) {
        return ApiResponse.ok("Listing created", listingService.createListing(authentication, request));
    }

    @PatchMapping("/{listingId}")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<ListingDetailResponse> update(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody UpdateListingRequest request
    ) {
        return ApiResponse.ok("Listing updated", listingService.updateListing(authentication, listingId, request));
    }

    @PostMapping("/{listingId}/publish")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<ListingDetailResponse> publish(
            Authentication authentication,
            @PathVariable Long listingId
    ) {
        return ApiResponse.ok("Listing published", listingService.publishListing(authentication, listingId));
    }

    @PostMapping("/{listingId}/media")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<ListingDetailResponse.MediaItemDto> addMedia(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody AddListingMediaRequest request
    ) {
        return ApiResponse.ok("Media added to listing", listingService.addMedia(authentication, listingId, request));
    }
}
