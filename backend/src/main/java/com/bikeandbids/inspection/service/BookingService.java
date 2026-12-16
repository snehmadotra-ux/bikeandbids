package com.bikeandbids.inspection.service;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ConflictException;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.common.exception.ResourceNotFoundException;
import com.bikeandbids.inspection.dto.BookingResponse;
import com.bikeandbids.inspection.dto.CompleteHandoverRequest;
import com.bikeandbids.inspection.dto.CreateBookingRequest;
import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.model.InspectionReport;
import com.bikeandbids.inspection.model.MechanicProfile;
import com.bikeandbids.inspection.repository.DeliveryBookingRepository;
import com.bikeandbids.inspection.repository.InspectionReportRepository;
import com.bikeandbids.inspection.repository.MechanicProfileRepository;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import com.bikeandbids.listing.repository.BikeListingRepository;
import com.bikeandbids.offer.model.Offer;
import com.bikeandbids.offer.model.OfferStatus;
import com.bikeandbids.offer.repository.OfferRepository;
import com.bikeandbids.payment.service.BookingPaymentService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private static final List<BookingStatus> TERMINAL_BOOKING_STATUSES = List.of(
            BookingStatus.WALK_AWAY,
            BookingStatus.CANCELLED_SELLER_FLAGGED
    );

    private final AuthService authService;
    private final BikeListingRepository listingRepository;
    private final AuctionRepository auctionRepository;
    private final OfferRepository offerRepository;
    private final DeliveryBookingRepository bookingRepository;
    private final MechanicProfileRepository mechanicRepository;
    private final InspectionReportRepository reportRepository;
    private final BookingPaymentService paymentService;
    private final BigDecimal defaultBookingFee;

    public BookingService(
            AuthService authService,
            BikeListingRepository listingRepository,
            AuctionRepository auctionRepository,
            OfferRepository offerRepository,
            DeliveryBookingRepository bookingRepository,
            MechanicProfileRepository mechanicRepository,
            InspectionReportRepository reportRepository,
            BookingPaymentService paymentService,
            @Value("${app.booking.default-fee-inr:499.00}") BigDecimal defaultBookingFee
    ) {
        this.authService = authService;
        this.listingRepository = listingRepository;
        this.auctionRepository = auctionRepository;
        this.offerRepository = offerRepository;
        this.bookingRepository = bookingRepository;
        this.mechanicRepository = mechanicRepository;
        this.reportRepository = reportRepository;
        this.paymentService = paymentService;
        this.defaultBookingFee = defaultBookingFee;
    }

    @Transactional
    public BookingResponse createBooking(Authentication auth, CreateBookingRequest request) {
        User buyer = authService.resolveOrSyncCurrentUser(auth);
        BikeListing listing = listingRepository.findById(request.listingId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + request.listingId()));

        if (listing.getSeller().getId().equals(buyer.getId())) {
            throw new ForbiddenAccessException("Sellers cannot book an inspection on their own bike");
        }
        if (listing.getStatus() != ListingStatus.SOLD) {
            throw new BusinessRuleException("Delivery booking requires an ended winning auction or accepted offer");
        }
        if (bookingRepository.existsByListingIdAndStatusNotIn(listing.getId(), TERMINAL_BOOKING_STATUSES)) {
            throw new ConflictException("An active delivery booking already exists for listing " + listing.getId());
        }

        BigDecimal agreedPrice = resolveAgreedPriceForBuyer(listing, buyer);
        DeliveryBooking saved = bookingRepository.save(new DeliveryBooking(
                listing,
                buyer,
                listing.getSeller(),
                agreedPrice,
                defaultBookingFee,
                request.meetupAddress().trim(),
                request.scheduledAt()
        ));
        return BookingResponse.from(saved, null);
    }

    @Transactional
    public BookingResponse payBookingFee(Authentication auth, Long bookingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = findBookingOrThrow(bookingId);

        if (!booking.getBuyer().getId().equals(caller.getId()) && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only the booking buyer can pay the inspection booking fee");
        }
        if (booking.getStatus() != BookingStatus.PRICE_AGREED) {
            throw new BusinessRuleException("Booking fee can only be paid in PRICE_AGREED state");
        }

        paymentService.collectBookingFee(booking.getId(), booking.getBookingFee(), caller.getEmail());
        booking.markFeePaid();
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listOpenSlots(Authentication auth) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        if (caller.getRole() != Role.MECHANIC && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only mechanics or admins can view open inspection slots");
        }
        return bookingRepository.findByStatusOrderByScheduledAtAsc(BookingStatus.BOOKING_FEE_PAID)
                .stream()
                .map(b -> BookingResponse.from(b, null))
                .toList();
    }

    @Transactional
    public BookingResponse assignMechanic(Authentication auth, Long bookingId, Long mechanicProfileId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = findBookingOrThrow(bookingId);

        if (booking.getStatus() != BookingStatus.BOOKING_FEE_PAID) {
            throw new BusinessRuleException("Mechanic can only be assigned after booking fee is paid");
        }

        MechanicProfile mechanic;
        if (caller.getRole() == Role.MECHANIC) {
            mechanic = mechanicRepository.findByUserId(caller.getId())
                    .orElseGet(() -> mechanicRepository.save(
                            new MechanicProfile(caller, caller.getCity(), "General Two-Wheeler Inspection")));
            if (!mechanic.isAvailable()) {
                throw new BusinessRuleException("Your mechanic profile is currently marked unavailable");
            }
        } else if (caller.getRole() == Role.ADMIN) {
            if (mechanicProfileId == null) {
                throw new BusinessRuleException("mechanicProfileId is required when assigning as ADMIN");
            }
            mechanic = mechanicRepository.findById(mechanicProfileId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Mechanic profile not found: " + mechanicProfileId));
        } else {
            throw new ForbiddenAccessException("Only MECHANIC or ADMIN accounts can claim/assign delivery inspections");
        }

        if (mechanic.getUser().getId().equals(booking.getBuyer().getId())
                || mechanic.getUser().getId().equals(booking.getSeller().getId())) {
            throw new ForbiddenAccessException("Buyer or seller cannot inspect their own transaction");
        }

        booking.assignMechanic(mechanic);
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse startInspection(Authentication auth, Long bookingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = findBookingOrThrow(bookingId);

        if (booking.getMechanic() == null || !booking.getMechanic().getUser().getId().equals(caller.getId())) {
            throw new ForbiddenAccessException("Only the assigned mechanic can start the inspection");
        }
        if (booking.getStatus() != BookingStatus.MECHANIC_ASSIGNED) {
            throw new BusinessRuleException("Inspection can only start from MECHANIC_ASSIGNED status");
        }
        booking.transitionStatus(BookingStatus.INSPECTION_LIVE);
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse completeHandover(Authentication auth, Long bookingId, CompleteHandoverRequest request) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = findBookingOrThrow(bookingId);

        boolean isBuyer = booking.getBuyer().getId().equals(caller.getId());
        boolean isAssignedMechanic = booking.getMechanic() != null
                && booking.getMechanic().getUser().getId().equals(caller.getId());
        if (!isBuyer && !isAssignedMechanic && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("You are not authorized to finalize this handover");
        }

        boolean accepted = request != null && request.accepted();
        switch (booking.getStatus()) {
            case VERDICT_GREEN -> {
                if (!accepted) {
                    throw new BusinessRuleException("GREEN verdict deliveries must be completed as accepted");
                }
                booking.transitionStatus(BookingStatus.COMPLETED);
            }
            case VERDICT_YELLOW -> {
                booking.transitionStatus(accepted ? BookingStatus.COMPLETED : BookingStatus.WALK_AWAY);
                if (!accepted) {
                    booking.getListing().transitionStatus(ListingStatus.CLOSED);
                }
            }
            case VERDICT_RED -> {
                booking.transitionStatus(BookingStatus.CANCELLED_SELLER_FLAGGED);
                booking.getListing().transitionStatus(ListingStatus.CLOSED);
                paymentService.refundIfPaid(booking.getId());
            }
            default -> throw new BusinessRuleException(
                    "Handover completion requires an inspection verdict (current status: " + booking.getStatus() + ")");
        }

        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Authentication auth, Long bookingId) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        DeliveryBooking booking = findBookingOrThrow(bookingId);
        assertParticipantOrAdmin(booking, caller);
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Authentication auth) {
        User caller = authService.resolveOrSyncCurrentUser(auth);
        return bookingRepository.findAllForUser(caller.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private BigDecimal resolveAgreedPriceForBuyer(BikeListing listing, User buyer) {
        if (listing.getSaleType() == SaleType.AUCTION) {
            Auction auction = auctionRepository.findByListingId(listing.getId())
                    .orElseThrow(() -> new BusinessRuleException("No auction record found for AUCTION listing"));
            if (auction.getStatus() != AuctionStatus.ENDED_SOLD
                    || auction.getHighBidder() == null
                    || !auction.getHighBidder().getId().equals(buyer.getId())) {
                throw new ForbiddenAccessException("Only the winning bidder can book delivery for this auction");
            }
            return auction.getCurrentHighBid();
        }

        Offer acceptedOffer = offerRepository
                .findTopByListingIdAndBuyerIdAndStatusOrderByUpdatedAtDesc(
                        listing.getId(), buyer.getId(), OfferStatus.ACCEPTED)
                .orElseThrow(() -> new ForbiddenAccessException(
                        "Only the buyer with an accepted offer can book delivery for this listing"));
        return acceptedOffer.getOfferAmount();
    }

    private DeliveryBooking findBookingOrThrow(Long bookingId) {
        return bookingRepository.findWithParticipantsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery booking not found: " + bookingId));
    }

    private void assertParticipantOrAdmin(DeliveryBooking booking, User caller) {
        boolean isBuyer = booking.getBuyer().getId().equals(caller.getId());
        boolean isSeller = booking.getSeller().getId().equals(caller.getId());
        boolean isMechanic = booking.getMechanic() != null
                && booking.getMechanic().getUser().getId().equals(caller.getId());
        if (!isBuyer && !isSeller && !isMechanic && caller.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("You are not a participant of this delivery booking");
        }
    }

    private BookingResponse toResponse(DeliveryBooking booking) {
        InspectionReport report = reportRepository.findByBookingId(booking.getId()).orElse(null);
        return BookingResponse.from(booking, report);
    }
}
