package com.bikeandbids.inspection.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.inspection.dto.BookingResponse;
import com.bikeandbids.inspection.dto.CompleteHandoverRequest;
import com.bikeandbids.inspection.dto.CreateBookingRequest;
import com.bikeandbids.inspection.service.BookingService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ApiResponse<BookingResponse> createBooking(
            Authentication authentication,
            @Valid @RequestBody CreateBookingRequest request
    ) {
        return ApiResponse.ok("Delivery booking created", bookingService.createBooking(authentication, request));
    }

    @GetMapping("/mine")
    public ApiResponse<List<BookingResponse>> myBookings(Authentication authentication) {
        return ApiResponse.ok(bookingService.getMyBookings(authentication));
    }

    @GetMapping("/open-slots")
    @PreAuthorize("hasAnyRole('MECHANIC', 'ADMIN')")
    public ApiResponse<List<BookingResponse>> openSlots(Authentication authentication) {
        return ApiResponse.ok(bookingService.listOpenSlots(authentication));
    }

    @GetMapping("/{bookingId}")
    public ApiResponse<BookingResponse> getBooking(
            Authentication authentication,
            @PathVariable Long bookingId
    ) {
        return ApiResponse.ok(bookingService.getBooking(authentication, bookingId));
    }

    @PostMapping("/{bookingId}/pay-fee")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ApiResponse<BookingResponse> payFee(
            Authentication authentication,
            @PathVariable Long bookingId
    ) {
        return ApiResponse.ok("Inspection booking fee paid", bookingService.payBookingFee(authentication, bookingId));
    }

    @PostMapping("/{bookingId}/assign-mechanic")
    @PreAuthorize("hasAnyRole('MECHANIC', 'ADMIN')")
    public ApiResponse<BookingResponse> assignMechanic(
            Authentication authentication,
            @PathVariable Long bookingId,
            @RequestParam(required = false) Long mechanicProfileId
    ) {
        return ApiResponse.ok("Mechanic assigned to delivery booking", bookingService.assignMechanic(authentication, bookingId, mechanicProfileId));
    }

    @PostMapping("/{bookingId}/start-inspection")
    @PreAuthorize("hasRole('MECHANIC')")
    public ApiResponse<BookingResponse> startInspection(
            Authentication authentication,
            @PathVariable Long bookingId
    ) {
        return ApiResponse.ok("Inspection started", bookingService.startInspection(authentication, bookingId));
    }

    @PostMapping("/{bookingId}/complete")
    public ApiResponse<BookingResponse> completeHandover(
            Authentication authentication,
            @PathVariable Long bookingId,
            @RequestBody(required = false) CompleteHandoverRequest request
    ) {
        return ApiResponse.ok("Delivery booking finalized", bookingService.completeHandover(authentication, bookingId, request));
    }
}
