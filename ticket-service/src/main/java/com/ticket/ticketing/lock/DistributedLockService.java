package com.ticket.ticketing.lock;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class DistributedLockService {

    private static final String LOCK_KEY_PREFIX = "lock:seat:";
    private static final long LEASE_TIME_SECONDS = 3L;

    private final RedissonClient redissonClient;

    public DistributedLockService(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * No-Wait 분산 락: 즉시 획득하지 못하면 예외 발생
     */
    public <T> T executeWithLock(Long eventId, Long seatId, Supplier<T> task) {
        String lockKey = LOCK_KEY_PREFIX + eventId + ":" + seatId;
        RLock lock = redissonClient.getLock(lockKey);

        boolean acquired;
        try {
            acquired = lock.tryLock(0, LEASE_TIME_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SEAT_BEING_PROCESSED);
        }

        if (!acquired) {
            throw new BusinessException(ErrorCode.SEAT_BEING_PROCESSED);
        }

        try {
            return task.get();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
