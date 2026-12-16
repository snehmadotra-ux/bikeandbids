package com.bikeandbids.offer.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.offer.dto.OfferDecisionRequest;
import com.bikeandbids.offer.dto.OfferResponse;
import com.bikeandbids.offer.dto.SubmitOfferRequest;
import com.bikeandbids.offer.service.OfferService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @PostMapping("/listings/{listingId}/offers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ApiResponse<OfferResponse> submitOffer(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody SubmitOfferRequest request
    ) {
        return ApiResponse.ok("Offer submitted", offerService.submitOffer(authentication, listingId, request));
    }

    @GetMapping("/listings/{listingId}/offers")
    public ApiResponse<List<OfferResponse>> listOffers(
            Authentication authentication,
            @PathVariable Long listingId
    ) {
        return ApiResponse.ok(offerService.listOffersForListing(authentication, listingId));
    }

    @PostMapping("/offers/{offerId}/respond")
    public ApiResponse<OfferResponse> respond(
            Authentication authentication,
            @PathVariable Long offerId,
            @Valid @RequestBody OfferDecisionRequest request
    ) {
        return ApiResponse.ok("Offer updated", offerService.respondToOffer(authentication, offerId, request));
    }

    @PostMapping("/offers/{offerId}/withdraw")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ApiResponse<OfferResponse> withdraw(
            Authentication authentication,
            @PathVariable Long offerId
    ) {
        return ApiResponse.ok("Offer withdrawn", offerService.withdrawOffer(authentication, offerId));
    }
}
