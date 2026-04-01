package com.ticket.ticketing.dto.request;

import jakarta.validation.constraints.NotNull;

public record QueueEnterRequest(
        @NotNull(message = "공연 ID는 필수입니다.")
        Long eventId
) {}
