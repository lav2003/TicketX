package com.ticketx.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes seat status change events over WebSocket STOMP.
 *
 * Subscribers listen on: /topic/shows/{showId}/seats
 * Message body: SeatStatusEvent JSON
 */
@Service
@RequiredArgsConstructor
public class SeatStatusPublisher {

    private final SimpMessagingTemplate messaging;

    public void publish(Long showId, Long seatId, String status) {
        messaging.convertAndSend(
                "/topic/shows/" + showId + "/seats",
                new SeatStatusEvent(showId, seatId, status)
        );
    }
}
