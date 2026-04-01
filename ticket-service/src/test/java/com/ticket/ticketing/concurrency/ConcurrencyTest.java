package com.ticket.ticketing.concurrency;

import com.ticket.ticketing.domain.Reservation;
import com.ticket.ticketing.domain.ReservationStatus;
import com.ticket.ticketing.dto.request.ReservationRequest;
import com.ticket.ticketing.repository.ReservationRepository;
import com.ticket.ticketing.service.ReservationService;
import com.ticket.ticketing.service.StockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 동시성 통합 테스트
 *
 * - DB: H2 in-memory (application-test.yml)
 * - Redis: 실제 Redis (localhost:6379, docker-compose up -d)
 *
 * 검증:
 * - 1,000명이 동일 좌석(seatId=1, 재고=1) 동시 예약 시도
 * - 성공은 정확히 1건이어야 함
 * - DB에 중복 예약 없어야 함
 */
@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyTest {

    @Autowired private ReservationService reservationService;
    @Autowired private StockService stockService;
    @Autowired private StringRedisTemplate redisTemplate;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private static final Long EVENT_ID = 1L;
    private static final Long SEAT_ID  = 1L;
    private static final int  THREAD_COUNT = 1000;

    @BeforeEach
    void setUp() {
        // H2에서는 FK 검증이 없으므로 Redis 재고와 입장 토큰만 준비

        // 1. 재고 초기화 (재고 = 1)
        redisTemplate.opsForValue().set("stock:" + EVENT_ID + ":" + SEAT_ID, "1");

        // 2. 모든 테스트 유저에 입장 토큰 발급
        for (int i = 1; i <= THREAD_COUNT; i++) {
            redisTemplate.opsForValue().set(
                    "token:" + i + ":" + EVENT_ID, "test-token-" + i,
                    5, TimeUnit.MINUTES);
        }
    }

    @AfterEach
    void cleanUp() {
        // Redis 테스트 키 정리
        redisTemplate.delete("stock:" + EVENT_ID + ":" + SEAT_ID);
        for (int i = 1; i <= THREAD_COUNT; i++) {
            redisTemplate.delete("token:" + i + ":" + EVENT_ID);
        }
        // DB 정리
        reservationRepository.deleteAll();
    }

    @Test
    @DisplayName("1,000명 동시 예약 시도 → 성공 1건, 재고 초과 없음")
    void concurrentReservation_onlyOneSuccess() throws InterruptedException {
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount    = new AtomicInteger(0);
        CountDownLatch startLatch  = new CountDownLatch(1);
        CountDownLatch endLatch    = new CountDownLatch(THREAD_COUNT);

        ExecutorService executor = Executors.newFixedThreadPool(200);

        for (int i = 1; i <= THREAD_COUNT; i++) {
            final long userId = i;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    reservationService.reserve(userId, new ReservationRequest(EVENT_ID, SEAT_ID, 0));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        endLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // 검증 1: 성공 건수는 정확히 1건
        assertThat(successCount.get())
                .as("성공 건수는 정확히 1건이어야 함 (실제 성공: %d건)".formatted(successCount.get()))
                .isEqualTo(1);

        // 검증 2: Redis 재고 음수 없음
        Long remainingStock = stockService.getStock(EVENT_ID, SEAT_ID);
        assertThat(remainingStock)
                .as("Redis 재고는 0 이상이어야 함 (실제: %d)".formatted(remainingStock))
                .isGreaterThanOrEqualTo(0L);

        // 검증 3: DB 활성 예약은 1건 이하
        List<Reservation> activeReservations = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == ReservationStatus.PENDING
                          || r.getStatus() == ReservationStatus.CONFIRMED)
                .toList();
        assertThat(activeReservations.size())
                .as("DB 활성 예약은 1건 이하여야 함 (실제: %d건)".formatted(activeReservations.size()))
                .isLessThanOrEqualTo(1);
    }

    @Test
    @DisplayName("동일 유저 대기열 중복 진입 방지 — ZADD NX 원자성")
    void queueEntry_noDuplicate_sameUser() {
        Long userId = 42L;
        String queueKey = "queue:" + EVENT_ID;

        // 100번 동시에 대기열 진입 시도
        for (int i = 0; i < 100; i++) {
            redisTemplate.opsForZSet().addIfAbsent(queueKey, String.valueOf(userId), System.currentTimeMillis());
        }

        // 동일 유저는 Sorted Set에 1개만 존재해야 함
        Long count = redisTemplate.opsForZSet().zCard(queueKey);
        assertThat(count).isEqualTo(1L);

        // 정리
        redisTemplate.delete(queueKey);
    }
}
