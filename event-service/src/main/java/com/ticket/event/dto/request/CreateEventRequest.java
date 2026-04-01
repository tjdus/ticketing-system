package com.ticket.event.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank(message = "공연명은 필수입니다.")
        String name,

        @NotBlank(message = "공연장은 필수입니다.")
        String venue,

        String description,

        @NotNull(message = "공연 시작일은 필수입니다.")
        @Future(message = "공연 시작일은 미래여야 합니다.")
        LocalDateTime startDate,

        @NotNull(message = "티켓 오픈 시각은 필수입니다.")
        LocalDateTime openAt,

        @Min(value = 1, message = "좌석 수는 1 이상이어야 합니다.")
        int totalSeats
) {}
