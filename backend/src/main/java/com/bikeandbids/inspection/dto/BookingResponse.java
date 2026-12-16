package com.bikeandbids.inspection.dto;

import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.model.InspectionReport;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long id,
        Long listingId,
        String listingTitle,
        Long buyerId,
        String buyerName,
        Long sellerId,
        String sellerName,
        Long mechanicProfileId,
        String mechanicName,
        BigDecimal agreedPrice,
        BigDecimal bookingFee,
        BigDecimal adjustedPayableAmount,
        String meetupAddress,
        Instant scheduledAt,
        BookingStatus status,
        Instant createdAt
) {
    public static BookingResponse from(DeliveryBooking booking, InspectionReport report) {
        BigDecimal adjusted = booking.getAgreedPrice();
        if (report != null && report.getRepairDeduction() != null) {
            adjusted = booking.getAgreedPrice().subtract(report.getRepairDeduction()).max(BigDecimal.ZERO);
        }
        String title = booking.getListing().getModelYear()
                + " " + booking.getListing().getBrand()
                + " " + booking.getListing().getModel();
        return new BookingResponse(
                booking.getId(),
                booking.getListing().getId(),
                title,
                booking.getBuyer().getId(),
                booking.getBuyer().getFullName(),
                booking.getSeller().getId(),
                booking.getSeller().getFullName(),
                booking.getMechanic() != null ? booking.getMechanic().getId() : null,
                booking.getMechanic() != null ? booking.getMechanic().getUser().getFullName() : null,
                booking.getAgreedPrice(),
                booking.getBookingFee(),
                adjusted,
                booking.getMeetupAddress(),
                booking.getScheduledAt(),
                booking.getStatus(),
                booking.getCreatedAt()
        );
    }
}
