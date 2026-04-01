package com.ticket.ticketing.dto.response;

public record QueueStatusResponse(
        Long userId,
        Long eventId,
        String status,       // WAITING, ADMITTED
        Long rank,           // 현재 대기 순번 (1부터 시작, ADMITTED이면 null)
        Long totalWaiting,   // 전체 대기 인원
        String admissionToken // 입장 토큰 (ADMITTED일 때만 제공)
) {
    public static QueueStatusResponse waiting(Long userId, Long eventId, Long rank, Long totalWaiting) {
        return new QueueStatusResponse(userId, eventId, "WAITING", rank, totalWaiting, null);
    }

    public static QueueStatusResponse admitted(Long userId, Long eventId, String token) {
        return new QueueStatusResponse(userId, eventId, "ADMITTED", null, null, token);
    }
}
