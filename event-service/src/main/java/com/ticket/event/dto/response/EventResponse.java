package com.ticket.event.dto.response;

import com.ticket.event.domain.Event;

import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String name,
        String venue,
        String description,
        LocalDateTime startDate,
        LocalDateTime openAt,
        int totalSeats,
        String status,
        LocalDateTime createdAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getName(),
                event.getVenue(),
                event.getDescription(),
                event.getStartDate(),
                event.getOpenAt(),
                event.getTotalSeats(),
                event.getStatus().name(),
                event.getCreatedAt()
        );
    }
}
