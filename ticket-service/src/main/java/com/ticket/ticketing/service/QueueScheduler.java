package com.ticket.ticketing.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class QueueScheduler {

    private static final Logger log = LoggerFactory.getLogger(QueueScheduler.class);

    private final QueueService queueService;

    public QueueScheduler(QueueService queueService) {
        this.queueService = queueService;
    }

    /**
     * 1초마다 활성 이벤트별로 대기열 앞 100명을 입장 처리
     */
    @Scheduled(fixedDelay = 1000)
    public void processQueue() {
        Set<String> activeEventIds = queueService.getActiveEventIds();
        if (activeEventIds.isEmpty()) {
            return;
        }

        for (String eventIdStr : activeEventIds) {
            try {
                Long eventId = Long.parseLong(eventIdStr);
                Long queueSize = queueService.getQueueSize(eventId);

                if (queueSize > 0) {
                    queueService.admitBatch(eventId);
                    log.debug("Queue processed - eventId: {}, admitted: {}, remaining: {}",
                            eventId, Math.min(queueSize, 100), Math.max(0, queueSize - 100));
                }
            } catch (Exception e) {
                log.error("Queue processing failed for eventId: {}", eventIdStr, e);
            }
        }
    }
}
