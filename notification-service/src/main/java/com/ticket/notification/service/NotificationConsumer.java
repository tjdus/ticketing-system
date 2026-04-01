package com.ticket.notification.service;

import com.ticket.common.event.NotificationMessage;
import com.ticket.notification.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 알림 발송 시뮬레이터.
 * 실제 이메일/SMS 대신 2~4초의 지연을 주어 외부 발송을 모사한다.
 */
@Slf4j
@Component
public class NotificationConsumer {

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consume(NotificationMessage message) {
        log.info("[Notification] 발송 시작 userId={} type={} reservationId={}",
                message.userId(), message.type(), message.reservationId());

        simulateSending(message.type());

        log.info("[Notification] 발송 완료 userId={} type={} message={}",
                message.userId(), message.type(), message.message());
    }

    /**
     * 알림 유형에 따라 지연 시간을 달리 적용
     * - PAYMENT_SUCCESS: 2~3초 (이메일 + SMS 모사)
     * - PAYMENT_FAILED:  1~2초 (SMS 모사)
     */
    private void simulateSending(String type) {
        try {
            long delayMs = switch (type) {
                case "PAYMENT_SUCCESS" -> ThreadLocalRandom.current().nextLong(2000, 3001);
                case "PAYMENT_FAILED"  -> ThreadLocalRandom.current().nextLong(1000, 2001);
                default                -> 1000L;
            };
            log.debug("[Notification] 발송 지연 {}ms type={}", delayMs, type);
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
