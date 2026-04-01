package com.ticket.payment.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * PG사 API를 모사하는 Mock 서비스.
 * 실제 외부 호출 대신 1~3초의 처리 지연을 주고,
 * 10% 확률로 결제 실패를 발생시킨다.
 */
@Slf4j
@Service
public class MockPgService {

    private static final double FAILURE_RATE = 0.10; // 10% 실패 확률

    public PgResult process(Long reservationId, int amount) {
        log.info("[MockPG] 결제 요청 시작 reservationId={} amount={}원", reservationId, amount);

        // 1~3초 처리 지연 시뮬레이션
        simulateNetworkDelay();

        if (ThreadLocalRandom.current().nextDouble() < FAILURE_RATE) {
            String reason = randomFailureReason();
            log.warn("[MockPG] 결제 실패 reservationId={} reason={}", reservationId, reason);
            return PgResult.failed(reason);
        }

        String txId = "PG-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        log.info("[MockPG] 결제 성공 reservationId={} txId={}", reservationId, txId);
        return PgResult.success(txId);
    }

    private void simulateNetworkDelay() {
        try {
            long delayMs = ThreadLocalRandom.current().nextLong(1000, 3001); // 1~3초
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String randomFailureReason() {
        String[] reasons = {
                "잔액 부족",
                "카드 한도 초과",
                "카드 정지",
                "PG 서버 오류",
                "결제 시간 초과"
        };
        return reasons[new Random().nextInt(reasons.length)];
    }

    public record PgResult(boolean success, String pgTransactionId, String failureReason) {
        static PgResult success(String txId) {
            return new PgResult(true, txId, null);
        }
        static PgResult failed(String reason) {
            return new PgResult(false, null, reason);
        }
    }
}
