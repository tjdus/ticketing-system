package com.ticket.common.event;

/**
 * payment-service → notification-service
 * RabbitMQ Queue: notification.queue
 */
public record NotificationMessage(
        Long userId,
        Long reservationId,
        String type,    // "PAYMENT_SUCCESS" | "PAYMENT_FAILED"
        String message
) {}
