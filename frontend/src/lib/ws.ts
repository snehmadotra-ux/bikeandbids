import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { BidPlacedEvent } from '../types/api';

export function subscribeToAuctionBids(
  auctionId: number,
  onBid: (event: BidPlacedEvent) => void,
  onConnectionChange?: (connected: boolean) => void
): () => void {
  const client = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    reconnectDelay: 3000,
    onConnect: () => {
      onConnectionChange?.(true);
      client.subscribe(`/topic/auctions/${auctionId}`, (message) => {
        try {
          const parsed = JSON.parse(message.body) as BidPlacedEvent;
          onBid(parsed);
        } catch (err) {
          console.error('Failed to parse WebSocket bid event:', err);
        }
      });
    },
    onDisconnect: () => {
      onConnectionChange?.(false);
    },
    onWebSocketClose: () => {
      onConnectionChange?.(false);
    },
  });

  client.activate();

  return () => {
    void client.deactivate();
  };
}
