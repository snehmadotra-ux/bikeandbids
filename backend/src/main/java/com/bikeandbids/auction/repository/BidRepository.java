package com.bikeandbids.auction.repository;

import com.bikeandbids.auction.model.Bid;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BidRepository extends JpaRepository<Bid, Long> {

    @EntityGraph(attributePaths = {"bidder"})
    List<Bid> findByAuctionIdOrderByAmountDescPlacedAtAsc(Long auctionId);

    long countByAuctionId(Long auctionId);

    @Modifying
    @Query("update Bid b set b.winning = false where b.auction.id = :auctionId and b.winning = true")
    int clearWinningFlags(@Param("auctionId") Long auctionId);
}
