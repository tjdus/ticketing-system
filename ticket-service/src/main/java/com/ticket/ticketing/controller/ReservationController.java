package com.ticket.ticketing.controller;

import com.ticket.common.response.ApiResponse;
import com.ticket.ticketing.dto.request.ReservationRequest;
import com.ticket.ticketing.dto.response.ReservationResponse;
import com.ticket.ticketing.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReservationResponse> reserve(@AuthenticationPrincipal Long userId,
                                                     @Valid @RequestBody ReservationRequest request) {
        return ApiResponse.ok(reservationService.reserve(userId, request));
    }

    @GetMapping("/{reservationId}")
    public ApiResponse<ReservationResponse> get(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long reservationId) {
        return ApiResponse.ok(reservationService.getReservation(userId, reservationId));
    }

    @GetMapping("/my")
    public ApiResponse<List<ReservationResponse>> myReservations(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(reservationService.getMyReservations(userId));
    }

    @DeleteMapping("/{reservationId}")
    public ApiResponse<ReservationResponse> cancel(@AuthenticationPrincipal Long userId,
                                                    @PathVariable Long reservationId) {
        return ApiResponse.ok(reservationService.cancel(userId, reservationId));
    }
}
