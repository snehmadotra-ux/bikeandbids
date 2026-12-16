package com.bikeandbids.auction.controller;

import com.bikeandbids.auction.dto.AuctionResponse;
import com.bikeandbids.auction.dto.BidResponse;
import com.bikeandbids.auction.dto.CreateAuctionRequest;
import com.bikeandbids.auction.dto.PlaceBidRequest;
import com.bikeandbids.auction.service.AuctionService;
import com.bikeandbids.auction.service.BidService;
import com.bikeandbids.common.dto.ApiResponse;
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
public class AuctionController {

    private final AuctionService auctionService;
    private final BidService bidService;

    public AuctionController(AuctionService auctionService, BidService bidService) {
        this.auctionService = auctionService;
        this.bidService = bidService;
    }

    @PostMapping("/listings/{listingId}/auction")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ApiResponse<AuctionResponse> createAuction(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody CreateAuctionRequest request
    ) {
        return ApiResponse.ok("Auction created", auctionService.createAuction(authentication, listingId, request));
    }

    @GetMapping("/listings/{listingId}/auction")
    public ApiResponse<AuctionResponse> getAuctionByListing(@PathVariable Long listingId) {
        return ApiResponse.ok(auctionService.getAuctionByListing(listingId));
    }

    @GetMapping("/auctions/{auctionId}")
    public ApiResponse<AuctionResponse> getAuction(@PathVariable Long auctionId) {
        return ApiResponse.ok(auctionService.getAuction(auctionId));
    }

    @GetMapping("/auctions/{auctionId}/bids")
    public ApiResponse<List<BidResponse>> getBids(@PathVariable Long auctionId) {
        return ApiResponse.ok(auctionService.getBidHistory(auctionId));
    }

    @PostMapping("/auctions/{auctionId}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ApiResponse<BidResponse> placeBid(
            Authentication authentication,
            @PathVariable Long auctionId,
            @Valid @RequestBody PlaceBidRequest request
    ) {
        return ApiResponse.ok("Bid placed", bidService.placeBid(authentication, auctionId, request.amount()));
    }
}
