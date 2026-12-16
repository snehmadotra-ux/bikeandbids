package com.bikeandbids.listing.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.listing.dto.CommentResponse;
import com.bikeandbids.listing.dto.CreateCommentRequest;
import com.bikeandbids.listing.service.ListingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/listings/{listingId}/comments")
public class CommentController {

    private final ListingService listingService;

    public CommentController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    public ApiResponse<List<CommentResponse>> list(@PathVariable Long listingId) {
        return ApiResponse.ok(listingService.getComments(listingId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CommentResponse> create(
            Authentication authentication,
            @PathVariable Long listingId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return ApiResponse.ok("Comment posted", listingService.addComment(authentication, listingId, request));
    }
}
