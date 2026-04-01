package com.ticket.ticketing.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class StockService {

    private static final String STOCK_KEY_PREFIX = "stock:";

    private final StringRedisTemplate redisTemplate;

    public StockService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 재고 1 감소 (원자적 DECR)
     * 결과가 0 미만이면 즉시 복구하고 예외 발생
     */
    public void decreaseStock(Long eventId, Long seatId) {
        String key = STOCK_KEY_PREFIX + eventId + ":" + seatId;
        Long remaining = redisTemplate.opsForValue().decrement(key);

        if (remaining == null || remaining < 0) {
            // 음수가 되었으면 즉시 복구
            redisTemplate.opsForValue().increment(key);
            throw new BusinessException(ErrorCode.SEAT_ALREADY_RESERVED);
        }
    }

    /**
     * 재고 1 증가 (예약 취소 / 결제 실패 시 롤백)
     */
    public void increaseStock(Long eventId, Long seatId) {
        String key = STOCK_KEY_PREFIX + eventId + ":" + seatId;
        redisTemplate.opsForValue().increment(key);
    }

    public Long getStock(Long eventId, Long seatId) {
        String key = STOCK_KEY_PREFIX + eventId + ":" + seatId;
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0L;
    }

    public Long getTotalStock(Long eventId) {
        String key = STOCK_KEY_PREFIX + eventId;
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0L;
    }
}
