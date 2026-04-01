package com.ticket.event.dto.response;

import com.ticket.event.domain.Seat;

public record SeatResponse(
        Long id,
        Long eventId,
        String seatNumber,
        String grade,
        int price,
        String status
) {
    public static SeatResponse from(Seat seat) {
        return new SeatResponse(
                seat.getId(),
                seat.getEventId(),
                seat.getSeatNumber(),
                seat.getGrade(),
                seat.getPrice(),
                seat.getStatus().name()
        );
    }
}
