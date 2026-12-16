package com.bikeandbids.auction.ws;

import com.bikeandbids.auction.event.BidPlacedEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AuctionWsPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public AuctionWsPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBidPlaced(BidPlacedEvent event) {
        messagingTemplate.convertAndSend("/topic/auctions/" + event.auctionId(), event);
    }
}
