package com.ticket.ticketing.dto.response;

import com.ticket.ticketing.domain.Reservation;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long reservationId,
        Long userId,
        Long eventId,
        Long seatId,
        String status,
        LocalDateTime reservedAt,
        LocalDateTime expiresAt
) {
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getUserId(),
                reservation.getEventId(),
                reservation.getSeatId(),
                reservation.getStatus().name(),
                reservation.getReservedAt(),
                reservation.getExpiresAt()
        );
    }
}
