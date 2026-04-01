package com.ticket.payment.kafka;

import com.ticket.common.event.ReservationEvent;
import com.ticket.payment.config.RabbitMQConfig;
import com.ticket.payment.dto.PaymentMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * ticket.reserved Kafka 이벤트 수신
 * → RabbitMQ payment.queue 에 적재 (비동기 처리 분리)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationEventConsumer {

    private final RabbitTemplate rabbitTemplate;

    @KafkaListener(
            topics = "ticket.reserved",
            groupId = "payment-service",
            containerFactory = "reservationEventKafkaListenerContainerFactory"
    )
    public void consume(ReservationEvent event) {
        log.info("[Kafka] ticket.reserved 수신 reservationId={}", event.reservationId());

        PaymentMessage message = new PaymentMessage(
                event.reservationId(),
                event.userId(),
                event.eventId(),
                event.seatId(),
                event.amount()
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.PAYMENT_EXCHANGE,
                RabbitMQConfig.PAYMENT_ROUTING_KEY,
                message);

        log.info("[RabbitMQ] payment.queue 적재 완료 reservationId={}", event.reservationId());
    }
}
