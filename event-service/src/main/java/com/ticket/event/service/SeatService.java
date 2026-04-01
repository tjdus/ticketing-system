package com.ticket.event.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.event.domain.Seat;
import com.ticket.event.domain.SeatStatus;
import com.ticket.event.dto.response.SeatResponse;
import com.ticket.event.repository.EventRepository;
import com.ticket.event.repository.SeatRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SeatService {

    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;

    public SeatService(SeatRepository seatRepository, EventRepository eventRepository) {
        this.seatRepository = seatRepository;
        this.eventRepository = eventRepository;
    }

    @Cacheable(value = "seats", key = "#eventId + ':' + #status")
    public List<SeatResponse> getSeats(Long eventId, String status) {
        if (!eventRepository.existsById(eventId)) {
            throw new BusinessException(ErrorCode.EVENT_NOT_FOUND);
        }

        List<Seat> seats;
        if (status != null) {
            SeatStatus seatStatus = SeatStatus.valueOf(status.toUpperCase());
            seats = seatRepository.findByEventIdAndStatus(eventId, seatStatus);
        } else {
            seats = seatRepository.findByEventId(eventId);
        }

        return seats.stream().map(SeatResponse::from).toList();
    }

    public SeatResponse getSeat(Long eventId, Long seatId) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SEAT_NOT_FOUND));
        if (!seat.getEventId().equals(eventId)) {
            throw new BusinessException(ErrorCode.SEAT_NOT_FOUND);
        }
        return SeatResponse.from(seat);
    }
}
