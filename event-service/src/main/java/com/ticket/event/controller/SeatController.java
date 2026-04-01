package com.ticket.event.controller;

import com.ticket.common.response.ApiResponse;
import com.ticket.event.dto.response.SeatResponse;
import com.ticket.event.service.SeatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/seats")
public class SeatController {

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @GetMapping
    public ApiResponse<List<SeatResponse>> list(@PathVariable Long eventId,
                                                 @RequestParam(required = false) String status) {
        return ApiResponse.ok(seatService.getSeats(eventId, status));
    }

    @GetMapping("/{seatId}")
    public ApiResponse<SeatResponse> get(@PathVariable Long eventId, @PathVariable Long seatId) {
        return ApiResponse.ok(seatService.getSeat(eventId, seatId));
    }
}
