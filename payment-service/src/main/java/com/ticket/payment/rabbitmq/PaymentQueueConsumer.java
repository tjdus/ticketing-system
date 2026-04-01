package com.ticket.payment.rabbitmq;

import com.ticket.payment.config.RabbitMQConfig;
import com.ticket.payment.dto.PaymentMessage;
import com.ticket.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ payment.queue 소비자
 * Mock PG 호출(1~3초 지연)을 포함한 실제 결제 처리
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentQueueConsumer {

    private final PaymentService paymentService;

    @RabbitListener(queues = RabbitMQConfig.PAYMENT_QUEUE)
    public void consume(PaymentMessage message) {
        log.info("[RabbitMQ] payment.queue 수신 reservationId={}", message.reservationId());
        paymentService.process(message);
    }
}
