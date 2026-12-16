package com.bikeandbids.auction.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.model.BaseEntity;
import com.bikeandbids.listing.model.BikeListing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auctions")
public class Auction extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false, unique = true)
    private BikeListing listing;

    @Column(name = "starting_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal startingPrice;

    @Column(name = "reserve_price", precision = 12, scale = 2)
    private BigDecimal reservePrice;

    @Column(name = "current_high_bid", precision = 12, scale = 2)
    private BigDecimal currentHighBid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "high_bidder_id")
    private User highBidder;

    @Column(name = "min_increment", nullable = false, precision = 12, scale = 2)
    private BigDecimal minIncrement;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "original_ends_at", nullable = false)
    private Instant originalEndsAt;

    @Column(name = "extension_count", nullable = false)
    private int extensionCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private AuctionStatus status;

    protected Auction() {
    }

    public Auction(
            BikeListing listing,
            BigDecimal startingPrice,
            BigDecimal reservePrice,
            BigDecimal minIncrement,
            Instant startsAt,
            Instant endsAt,
            AuctionStatus status
    ) {
        this.listing = listing;
        this.startingPrice = startingPrice;
        this.reservePrice = reservePrice;
        this.minIncrement = minIncrement;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.originalEndsAt = endsAt;
        this.extensionCount = 0;
        this.status = status;
    }

    public BikeListing getListing() {
        return listing;
    }

    public BigDecimal getStartingPrice() {
        return startingPrice;
    }

    public BigDecimal getReservePrice() {
        return reservePrice;
    }

    public BigDecimal getCurrentHighBid() {
        return currentHighBid;
    }

    public User getHighBidder() {
        return highBidder;
    }

    public BigDecimal getMinIncrement() {
        return minIncrement;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Instant getOriginalEndsAt() {
        return originalEndsAt;
    }

    public int getExtensionCount() {
        return extensionCount;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public BigDecimal nextMinimumBid() {
        if (currentHighBid == null) {
            return startingPrice;
        }
        return currentHighBid.add(minIncrement);
    }

    public void recordWinningBid(User bidder, BigDecimal amount) {
        this.highBidder = bidder;
        this.currentHighBid = amount;
    }

    public void extendEndsAt(Instant newEndsAt) {
        this.endsAt = newEndsAt;
        this.extensionCount++;
    }

    public void transitionStatus(AuctionStatus status) {
        this.status = status;
    }
}
