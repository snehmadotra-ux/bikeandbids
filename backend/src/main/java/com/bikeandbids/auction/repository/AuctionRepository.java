package com.bikeandbids.auction.repository;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a join fetch a.listing l join fetch l.seller where a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"listing", "listing.seller", "highBidder"})
    Optional<Auction> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"highBidder"})
    Optional<Auction> findByListingId(Long listingId);

    List<Auction> findByListingIdIn(List<Long> listingIds);

    List<Auction> findByStatusAndStartsAtLessThanEqual(AuctionStatus status, Instant now);

    List<Auction> findByStatusAndEndsAtLessThanEqual(AuctionStatus status, Instant now);
}
