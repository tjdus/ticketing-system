package com.ticket.ticketing.kafka;

import com.ticket.common.event.PaymentResultEvent;
import com.ticket.ticketing.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultConsumer {

    private final ReservationService reservationService;

    @KafkaListener(
            topics = "payment.completed",
            groupId = "ticket-service-payment",
            containerFactory = "paymentResultKafkaListenerContainerFactory"
    )
    public void handlePaymentCompleted(PaymentResultEvent event) {
        log.info("[Kafka] payment.completed 수신 reservationId={}", event.reservationId());
        reservationService.confirmByPayment(event);
    }

    @KafkaListener(
            topics = "payment.failed",
            groupId = "ticket-service-payment",
            containerFactory = "paymentResultKafkaListenerContainerFactory"
    )
    public void handlePaymentFailed(PaymentResultEvent event) {
        log.info("[Kafka] payment.failed 수신 reservationId={} reason={}", event.reservationId(), event.failureReason());
        reservationService.cancelByPaymentFailure(event);
    }
}
