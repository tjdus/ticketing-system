package com.ticket.payment.dto;

/**
 * RabbitMQ payment.queue 메시지
 * Kafka consumer → RabbitMQ producer → RabbitMQ consumer (Mock PG)
 */
public record PaymentMessage(
        Long reservationId,
        Long userId,
        Long eventId,
        Long seatId,
        int amount
) {}
