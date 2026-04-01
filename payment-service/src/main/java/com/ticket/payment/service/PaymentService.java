package com.ticket.payment.service;

import com.ticket.common.event.NotificationMessage;
import com.ticket.common.event.PaymentResultEvent;
import com.ticket.payment.config.RabbitMQConfig;
import com.ticket.payment.domain.Payment;
import com.ticket.payment.dto.PaymentMessage;
import com.ticket.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String TOPIC_COMPLETED = "payment.completed";
    private static final String TOPIC_FAILED    = "payment.failed";

    private final PaymentRepository paymentRepository;
    private final MockPgService mockPgService;
    private final KafkaTemplate<String, PaymentResultEvent> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public void process(PaymentMessage message) {
        // 중복 처리 방지
        if (paymentRepository.existsByReservationId(message.reservationId())) {
            log.warn("[Payment] 이미 처리된 예약 reservationId={}", message.reservationId());
            return;
        }

        Payment payment = Payment.builder()
                .reservationId(message.reservationId())
                .userId(message.userId())
                .amount(message.amount())
                .build();
        paymentRepository.save(payment);

        // Mock PG 호출 (1~3초 지연)
        MockPgService.PgResult pgResult = mockPgService.process(message.reservationId(), message.amount());

        if (pgResult.success()) {
            payment.success(pgResult.pgTransactionId());
            publishCompleted(message, pgResult.pgTransactionId());
            sendNotification(message, "PAYMENT_SUCCESS",
                    String.format("예약 %d번 결제가 완료되었습니다. (거래번호: %s)", message.reservationId(), pgResult.pgTransactionId()));
        } else {
            payment.fail(pgResult.failureReason());
            publishFailed(message, pgResult.failureReason());
            sendNotification(message, "PAYMENT_FAILED",
                    String.format("예약 %d번 결제가 실패했습니다. 사유: %s", message.reservationId(), pgResult.failureReason()));
        }
    }

    private void publishCompleted(PaymentMessage msg, String txId) {
        PaymentResultEvent event = new PaymentResultEvent(
                msg.reservationId(), msg.userId(), msg.eventId(), msg.seatId(),
                "SUCCESS", txId, null);
        kafkaTemplate.send(TOPIC_COMPLETED, String.valueOf(msg.reservationId()), event);
        log.info("[Kafka] payment.completed 발행 reservationId={}", msg.reservationId());
    }

    private void publishFailed(PaymentMessage msg, String reason) {
        PaymentResultEvent event = new PaymentResultEvent(
                msg.reservationId(), msg.userId(), msg.eventId(), msg.seatId(),
                "FAILED", null, reason);
        kafkaTemplate.send(TOPIC_FAILED, String.valueOf(msg.reservationId()), event);
        log.info("[Kafka] payment.failed 발행 reservationId={} reason={}", msg.reservationId(), reason);
    }

    private void sendNotification(PaymentMessage msg, String type, String message) {
        NotificationMessage notification = new NotificationMessage(
                msg.userId(), msg.reservationId(), type, message);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.NOTIFICATION_ROUTING_KEY,
                notification);
        log.info("[RabbitMQ] notification.queue 전송 userId={} type={}", msg.userId(), type);
    }
}
