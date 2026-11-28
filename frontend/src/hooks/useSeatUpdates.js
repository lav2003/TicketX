import { useEffect } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

/**
 * Subscribes to real-time seat status updates for a given show.
 *
 * @param {number|null} showId   - the show to watch
 * @param {function}    onUpdate - called with { showId, seatId, status }
 *
 * status values: "AVAILABLE" | "LOCKED" | "BOOKED"
 */
export function useSeatUpdates(showId, onUpdate) {
  useEffect(() => {
    if (!showId) return;

    const client = new Client({
      webSocketFactory: () =>
        new SockJS(`${window.location.origin}/ws`),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/topic/shows/${showId}/seats`, (msg) => {
          try {
            const event = JSON.parse(msg.body);
            onUpdate(event);
          } catch (e) {
            console.error('WS parse error', e);
          }
        });
      },
      onStompError: (frame) => {
        console.error('STOMP error', frame);
      },
    });

    client.activate();
    return () => client.deactivate();
  }, [showId]); // eslint-disable-line react-hooks/exhaustive-deps
}
