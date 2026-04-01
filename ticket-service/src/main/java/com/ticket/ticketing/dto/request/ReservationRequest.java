package com.ticket.ticketing.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReservationRequest(
        @NotNull(message = "공연 ID는 필수입니다.")
        Long eventId,

        @NotNull(message = "좌석 ID는 필수입니다.")
        Long seatId,

        @Min(value = 0, message = "금액은 0 이상이어야 합니다.")
        int amount
) {}
