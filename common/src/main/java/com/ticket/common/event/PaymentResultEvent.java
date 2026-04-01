package com.ticket.common.event;

/**
 * payment-service → ticket-service
 * Kafka Topic: payment.completed / payment.failed
 */
public record PaymentResultEvent(
        Long reservationId,
        Long userId,
        Long eventId,
        Long seatId,
        String status,           // "SUCCESS" | "FAILED"
        String pgTransactionId,  // 성공 시 PG 거래번호
        String failureReason     // 실패 시 사유
) {}
