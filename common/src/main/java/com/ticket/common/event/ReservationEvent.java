package com.ticket.common.event;

/**
 * ticket-service → payment-service
 * Kafka Topic: ticket.reserved
 */
public record ReservationEvent(
        Long reservationId,
        Long userId,
        Long eventId,
        Long seatId,
        int amount
) {}
