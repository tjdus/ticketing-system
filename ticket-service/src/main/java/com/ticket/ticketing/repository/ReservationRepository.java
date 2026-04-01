package com.ticket.ticketing.repository;

import com.ticket.ticketing.domain.Reservation;
import com.ticket.ticketing.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByUserId(Long userId);
    Optional<Reservation> findBySeatIdAndStatusIn(Long seatId, List<ReservationStatus> statuses);
    List<Reservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime now);
}
