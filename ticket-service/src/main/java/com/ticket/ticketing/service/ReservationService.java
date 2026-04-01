package com.ticket.ticketing.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.ticketing.domain.Reservation;
import com.ticket.ticketing.domain.ReservationStatus;
import com.ticket.ticketing.dto.request.ReservationRequest;
import com.ticket.ticketing.dto.response.ReservationResponse;
import com.ticket.ticketing.lock.DistributedLockService;
import com.ticket.ticketing.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final String TOKEN_KEY_PREFIX = "token:";
    private static final String RESERVATION_KEY_PREFIX = "reservation:";

    private final ReservationRepository reservationRepository;
    private final StockService stockService;
    private final DistributedLockService lockService;
    private final StringRedisTemplate redisTemplate;

    @Value("${reservation.temp-ttl-minutes:10}")
    private int tempTtlMinutes;

    public ReservationService(ReservationRepository reservationRepository,
                               StockService stockService,
                               DistributedLockService lockService,
                               StringRedisTemplate redisTemplate) {
        this.reservationRepository = reservationRepository;
        this.stockService = stockService;
        this.lockService = lockService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public ReservationResponse reserve(Long userId, ReservationRequest request) {
        Long eventId = request.eventId();
        Long seatId = request.seatId();

        // 1. 입장 토큰 검증
        validateAdmissionToken(userId, eventId);

        // 2. 분산 락 획득 후 예약 처리
        return lockService.executeWithLock(eventId, seatId, () ->
                processReservation(userId, eventId, seatId));
    }

    private ReservationResponse processReservation(Long userId, Long eventId, Long seatId) {
        // 3. Redis DECR 재고 감소 (원자적, 0 미만 시 예외 발생)
        stockService.decreaseStock(eventId, seatId);

        try {
            // 4. DB에 PENDING 예약 저장
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(tempTtlMinutes);
            Reservation reservation = Reservation.builder()
                    .userId(userId)
                    .eventId(eventId)
                    .seatId(seatId)
                    .expiresAt(expiresAt)
                    .build();
            Reservation saved = reservationRepository.save(reservation);

            // 5. Redis에 임시 예약 정보 저장 (TTL)
            String redisKey = buildReservationKey(userId, eventId, seatId);
            redisTemplate.opsForHash().put(redisKey, "reservationId", String.valueOf(saved.getId()));
            redisTemplate.opsForHash().put(redisKey, "expiresAt", expiresAt.toString());
            redisTemplate.expire(redisKey, tempTtlMinutes, TimeUnit.MINUTES);

            return ReservationResponse.from(saved);

        } catch (Exception e) {
            // DB 저장 실패 시 재고 롤백
            stockService.increaseStock(eventId, seatId);
            throw e;
        }
    }

    @Transactional
    public ReservationResponse cancel(Long userId, Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESERVATION_NOT_FOUND));

        if (!reservation.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (reservation.getStatus() == ReservationStatus.CANCELED) {
            throw new BusinessException(ErrorCode.RESERVATION_ALREADY_CANCELED);
        }

        reservation.cancel();

        // 재고 복구
        stockService.increaseStock(reservation.getEventId(), reservation.getSeatId());

        // Redis 임시 예약 삭제
        String redisKey = buildReservationKey(userId, reservation.getEventId(), reservation.getSeatId());
        redisTemplate.delete(redisKey);

        return ReservationResponse.from(reservation);
    }

    public ReservationResponse getReservation(Long userId, Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESERVATION_NOT_FOUND));
        if (!reservation.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return ReservationResponse.from(reservation);
    }

    public List<ReservationResponse> getMyReservations(Long userId) {
        return reservationRepository.findByUserId(userId).stream()
                .map(ReservationResponse::from)
                .toList();
    }

    private void validateAdmissionToken(Long userId, Long eventId) {
        String tokenKey = TOKEN_KEY_PREFIX + userId + ":" + eventId;
        Boolean exists = redisTemplate.hasKey(tokenKey);
        if (Boolean.FALSE.equals(exists)) {
            throw new BusinessException(ErrorCode.NOT_ADMITTED);
        }
    }

    private String buildReservationKey(Long userId, Long eventId, Long seatId) {
        return RESERVATION_KEY_PREFIX + userId + ":" + eventId + ":" + seatId;
    }
}
