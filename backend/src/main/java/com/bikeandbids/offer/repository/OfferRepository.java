package com.bikeandbids.offer.repository;

import com.bikeandbids.offer.model.Offer;
import com.bikeandbids.offer.model.OfferStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    @EntityGraph(attributePaths = {"listing", "listing.seller", "buyer"})
    Optional<Offer> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"buyer"})
    List<Offer> findByListingIdOrderByCreatedAtDesc(Long listingId);

    @EntityGraph(attributePaths = {"buyer"})
    List<Offer> findByListingIdAndBuyerIdOrderByCreatedAtDesc(Long listingId, Long buyerId);

    Optional<Offer> findTopByListingIdAndBuyerIdAndStatusOrderByUpdatedAtDesc(
            Long listingId,
            Long buyerId,
            OfferStatus status
    );
}
