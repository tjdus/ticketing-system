package com.ticket.ticketing.controller;

import com.ticket.common.response.ApiResponse;
import com.ticket.ticketing.dto.request.QueueEnterRequest;
import com.ticket.ticketing.dto.response.QueueStatusResponse;
import com.ticket.ticketing.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/queue")
public class QueueController {

    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    @PostMapping("/enter")
    public ApiResponse<QueueStatusResponse> enter(@AuthenticationPrincipal Long userId,
                                                   @Valid @RequestBody QueueEnterRequest request) {
        return ApiResponse.ok(queueService.enter(userId, request));
    }

    @GetMapping("/status")
    public ApiResponse<QueueStatusResponse> status(@AuthenticationPrincipal Long userId,
                                                    @RequestParam Long eventId) {
        return ApiResponse.ok(queueService.getStatus(userId, eventId));
    }

    @GetMapping("/info")
    public ApiResponse<Long> info(@RequestParam Long eventId) {
        return ApiResponse.ok(queueService.getQueueSize(eventId));
    }
}
