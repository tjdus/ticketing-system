package com.ticket.payment.service;

import com.ticket.common.event.NotificationMessage;
import com.ticket.common.event.PaymentResultEvent;
import com.ticket.payment.domain.Payment;
import com.ticket.payment.dto.PaymentMessage;
import com.ticket.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private MockPgService mockPgService;
    @Mock private KafkaTemplate<String, PaymentResultEvent> kafkaTemplate;
    @Mock private RabbitTemplate rabbitTemplate;

    private PaymentService paymentService;

    private static final PaymentMessage SUCCESS_MSG = new PaymentMessage(1L, 10L, 2L, 3L, 50000);
    private static final PaymentMessage FAIL_MSG    = new PaymentMessage(2L, 11L, 2L, 4L, 50000);

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, mockPgService, kafkaTemplate, rabbitTemplate);
    }

    @Test
    @DisplayName("결제 성공 시 payment.completed Kafka 발행 + PAYMENT_SUCCESS 알림 전송")
    void process_success() {
        given(paymentRepository.existsByReservationId(1L)).willReturn(false);
        given(paymentRepository.save(any(Payment.class))).willAnswer(inv -> inv.getArgument(0));
        given(mockPgService.process(eq(1L), eq(50000)))
                .willReturn(MockPgService.PgResult.success("PG-TX-12345"));

        paymentService.process(SUCCESS_MSG);

        // Kafka: payment.completed 발행 검증
        ArgumentCaptor<PaymentResultEvent> kafkaCaptor = ArgumentCaptor.forClass(PaymentResultEvent.class);
        verify(kafkaTemplate).send(eq("payment.completed"), eq("1"), kafkaCaptor.capture());
        PaymentResultEvent kafkaEvent = kafkaCaptor.getValue();
        assertThat(kafkaEvent.status()).isEqualTo("SUCCESS");
        assertThat(kafkaEvent.pgTransactionId()).isEqualTo("PG-TX-12345");
        assertThat(kafkaEvent.failureReason()).isNull();

        // RabbitMQ: notification.queue 알림 검증
        ArgumentCaptor<NotificationMessage> rabbitCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(rabbitTemplate).convertAndSend(anyString(), eq("notification"), rabbitCaptor.capture());
        NotificationMessage notification = rabbitCaptor.getValue();
        assertThat(notification.type()).isEqualTo("PAYMENT_SUCCESS");
        assertThat(notification.userId()).isEqualTo(10L);
        assertThat(notification.reservationId()).isEqualTo(1L);

        // payment.failed 는 발행되지 않아야 함
        verify(kafkaTemplate, never()).send(eq("payment.failed"), anyString(), any());
    }

    @Test
    @DisplayName("결제 실패 시 payment.failed Kafka 발행 + PAYMENT_FAILED 알림 전송")
    void process_fail() {
        given(paymentRepository.existsByReservationId(2L)).willReturn(false);
        given(paymentRepository.save(any(Payment.class))).willAnswer(inv -> inv.getArgument(0));
        given(mockPgService.process(eq(2L), eq(50000)))
                .willReturn(MockPgService.PgResult.failed("잔액 부족"));

        paymentService.process(FAIL_MSG);

        // Kafka: payment.failed 발행 검증
        ArgumentCaptor<PaymentResultEvent> kafkaCaptor = ArgumentCaptor.forClass(PaymentResultEvent.class);
        verify(kafkaTemplate).send(eq("payment.failed"), eq("2"), kafkaCaptor.capture());
        PaymentResultEvent kafkaEvent = kafkaCaptor.getValue();
        assertThat(kafkaEvent.status()).isEqualTo("FAILED");
        assertThat(kafkaEvent.failureReason()).isEqualTo("잔액 부족");
        assertThat(kafkaEvent.pgTransactionId()).isNull();

        // RabbitMQ: notification.queue 알림 검증
        ArgumentCaptor<NotificationMessage> rabbitCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(rabbitTemplate).convertAndSend(anyString(), eq("notification"), rabbitCaptor.capture());
        NotificationMessage notification = rabbitCaptor.getValue();
        assertThat(notification.type()).isEqualTo("PAYMENT_FAILED");

        // payment.completed 는 발행되지 않아야 함
        verify(kafkaTemplate, never()).send(eq("payment.completed"), anyString(), any());
    }

    @Test
    @DisplayName("동일 reservationId 중복 처리 시 PG 호출 없이 즉시 반환 (멱등성 보장)")
    void process_idempotent_skip() {
        given(paymentRepository.existsByReservationId(1L)).willReturn(true);

        paymentService.process(SUCCESS_MSG);

        // PG, Kafka, RabbitMQ 모두 호출되지 않아야 함
        verifyNoInteractions(mockPgService, kafkaTemplate, rabbitTemplate);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("결제 성공 시 PaymentResultEvent에 reservationId, userId, eventId, seatId 정확히 매핑")
    void process_success_eventFieldMapping() {
        given(paymentRepository.existsByReservationId(1L)).willReturn(false);
        given(paymentRepository.save(any(Payment.class))).willAnswer(inv -> inv.getArgument(0));
        given(mockPgService.process(any(), anyInt()))
                .willReturn(MockPgService.PgResult.success("PG-TX-99999"));

        paymentService.process(SUCCESS_MSG);

        ArgumentCaptor<PaymentResultEvent> captor = ArgumentCaptor.forClass(PaymentResultEvent.class);
        verify(kafkaTemplate).send(eq("payment.completed"), anyString(), captor.capture());

        PaymentResultEvent event = captor.getValue();
        assertThat(event.reservationId()).isEqualTo(1L);
        assertThat(event.userId()).isEqualTo(10L);
        assertThat(event.eventId()).isEqualTo(2L);
        assertThat(event.seatId()).isEqualTo(3L);
    }
}
