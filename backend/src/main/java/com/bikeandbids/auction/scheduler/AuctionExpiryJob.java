package com.bikeandbids.auction.scheduler;

import com.bikeandbids.auction.model.Auction;
import com.bikeandbids.auction.model.AuctionStatus;
import com.bikeandbids.auction.repository.AuctionRepository;
import com.bikeandbids.auction.service.AuctionService;
import com.bikeandbids.common.util.TimeProvider;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuctionExpiryJob {

    private final AuctionRepository auctionRepository;
    private final AuctionService auctionService;
    private final TimeProvider timeProvider;

    public AuctionExpiryJob(
            AuctionRepository auctionRepository,
            AuctionService auctionService,
            TimeProvider timeProvider
    ) {
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.timeProvider = timeProvider;
    }

    @Scheduled(fixedDelayString = "${app.auction.expiry-check-interval-ms:15000}")
    public void processAuctionTransitions() {
        Instant now = timeProvider.now();

        List<Auction> toStart = auctionRepository.findByStatusAndStartsAtLessThanEqual(AuctionStatus.SCHEDULED, now);
        for (Auction auction : toStart) {
            auctionService.activateScheduledAuction(auction.getId());
        }

        List<Auction> toExpire = auctionRepository.findByStatusAndEndsAtLessThanEqual(AuctionStatus.LIVE, now);
        for (Auction auction : toExpire) {
            auctionService.settleExpiredAuction(auction.getId());
        }
    }
}
