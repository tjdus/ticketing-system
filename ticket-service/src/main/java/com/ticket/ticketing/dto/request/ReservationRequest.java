package com.ticket.ticketing.dto.request;

import jakarta.validation.constraints.NotNull;

public record ReservationRequest(
        @NotNull(message = "공연 ID는 필수입니다.")
        Long eventId,

        @NotNull(message = "좌석 ID는 필수입니다.")
        Long seatId
) {}
