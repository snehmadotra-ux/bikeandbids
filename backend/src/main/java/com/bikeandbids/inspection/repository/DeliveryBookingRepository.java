package com.bikeandbids.inspection.repository;

import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeliveryBookingRepository extends JpaRepository<DeliveryBooking, Long> {

    @EntityGraph(attributePaths = {"listing", "buyer", "seller", "mechanic", "mechanic.user"})
    Optional<DeliveryBooking> findWithParticipantsById(Long id);

    Optional<DeliveryBooking> findTopByListingIdOrderByCreatedAtDesc(Long listingId);

    boolean existsByListingIdAndStatusNotIn(Long listingId, List<BookingStatus> terminalStatuses);

    @EntityGraph(attributePaths = {"listing", "buyer", "seller", "mechanic", "mechanic.user"})
    @Query("""
            select b from DeliveryBooking b
            where b.buyer.id = :userId
               or b.seller.id = :userId
               or (b.mechanic is not null and b.mechanic.user.id = :userId)
            order by b.createdAt desc
            """)
    List<DeliveryBooking> findAllForUser(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"listing", "buyer", "seller"})
    List<DeliveryBooking> findByStatusOrderByScheduledAtAsc(BookingStatus status);
}
