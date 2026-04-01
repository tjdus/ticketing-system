package com.ticket.ticketing.service;

import com.ticket.ticketing.dto.request.QueueEnterRequest;
import com.ticket.ticketing.dto.response.QueueStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class QueueService {

    private static final String QUEUE_KEY_PREFIX = "queue:";
    private static final String TOKEN_KEY_PREFIX = "token:";
    private static final String ACTIVE_EVENTS_KEY = "active-events";

    private final StringRedisTemplate redisTemplate;

    @Value("${queue.admission-token-ttl:300}")
    private long admissionTokenTtl;

    @Value("${queue.batch-size:100}")
    private int batchSize;

    public QueueService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 대기열 진입 (ZADD NX - 중복 진입 방지)
     * score = 현재 타임스탬프 (선착순 보장)
     */
    public QueueStatusResponse enter(Long userId, QueueEnterRequest request) {
        Long eventId = request.eventId();
        String queueKey = QUEUE_KEY_PREFIX + eventId;
        String member = String.valueOf(userId);
        double score = System.currentTimeMillis();

        // 이미 입장 토큰이 있으면 ADMITTED 상태 반환
        String tokenKey = TOKEN_KEY_PREFIX + userId + ":" + eventId;
        String existingToken = redisTemplate.opsForValue().get(tokenKey);
        if (existingToken != null) {
            return QueueStatusResponse.admitted(userId, eventId, existingToken);
        }

        // ZADD NX: 이미 대기열에 있으면 추가하지 않음
        Boolean added = redisTemplate.opsForZSet().addIfAbsent(queueKey, member, score);

        Long rank = getRank(queueKey, member);
        Long totalWaiting = redisTemplate.opsForZSet().size(queueKey);

        return QueueStatusResponse.waiting(userId, eventId, rank, totalWaiting);
    }

    /**
     * 대기열 상태 조회
     */
    public QueueStatusResponse getStatus(Long userId, Long eventId) {
        String tokenKey = TOKEN_KEY_PREFIX + userId + ":" + eventId;
        String token = redisTemplate.opsForValue().get(tokenKey);

        if (token != null) {
            return QueueStatusResponse.admitted(userId, eventId, token);
        }

        String queueKey = QUEUE_KEY_PREFIX + eventId;
        String member = String.valueOf(userId);
        Long rank = getRank(queueKey, member);
        Long totalWaiting = redisTemplate.opsForZSet().size(queueKey);

        if (rank == null) {
            // 대기열에 없고 토큰도 없으면 WAITING (재진입 필요)
            return QueueStatusResponse.waiting(userId, eventId, null, totalWaiting);
        }

        return QueueStatusResponse.waiting(userId, eventId, rank, totalWaiting);
    }

    /**
     * [스케줄러용] 특정 이벤트의 대기열에서 batchSize만큼 입장 처리
     */
    public void admitBatch(Long eventId) {
        String queueKey = QUEUE_KEY_PREFIX + eventId;

        // 앞 N명 조회 (score 오름차순 = 먼저 진입한 순서)
        Set<String> members = redisTemplate.opsForZSet().range(queueKey, 0, batchSize - 1);
        if (members == null || members.isEmpty()) {
            return;
        }

        for (String member : members) {
            Long userId = Long.parseLong(member);
            String token = UUID.randomUUID().toString();
            String tokenKey = TOKEN_KEY_PREFIX + userId + ":" + eventId;

            // 입장 토큰 발급 (TTL = 5분)
            redisTemplate.opsForValue().set(tokenKey, token, admissionTokenTtl, TimeUnit.SECONDS);
        }

        // 입장 처리된 유저를 대기열에서 제거
        String[] membersArray = members.toArray(new String[0]);
        redisTemplate.opsForZSet().remove(queueKey, (Object[]) membersArray);
    }

    /**
     * [스케줄러용] 활성 이벤트 목록 조회
     */
    public Set<String> getActiveEventIds() {
        Set<String> events = redisTemplate.opsForSet().members(ACTIVE_EVENTS_KEY);
        return events != null ? events : Set.of();
    }

    public Long getQueueSize(Long eventId) {
        Long size = redisTemplate.opsForZSet().size(QUEUE_KEY_PREFIX + eventId);
        return size != null ? size : 0L;
    }

    private Long getRank(String queueKey, String member) {
        Long rank = redisTemplate.opsForZSet().rank(queueKey, member);
        return rank != null ? rank + 1 : null; // 0-based → 1-based
    }
}
