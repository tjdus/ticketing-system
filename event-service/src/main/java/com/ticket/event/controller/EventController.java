package com.ticket.event.controller;

import com.ticket.common.response.ApiResponse;
import com.ticket.event.dto.request.CreateEventRequest;
import com.ticket.event.dto.response.EventResponse;
import com.ticket.event.service.EventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EventResponse> create(@Valid @RequestBody CreateEventRequest request) {
        return ApiResponse.ok(eventService.createEvent(request));
    }

    @GetMapping
    public ApiResponse<Page<EventResponse>> list(@PageableDefault(size = 20) Pageable pageable,
                                                  @RequestParam(required = false) String status) {
        if ("OPEN".equalsIgnoreCase(status)) {
            return ApiResponse.ok(eventService.getOpenEvents(pageable));
        }
        return ApiResponse.ok(eventService.getEvents(pageable));
    }

    @GetMapping("/{eventId}")
    public ApiResponse<EventResponse> get(@PathVariable Long eventId) {
        return ApiResponse.ok(eventService.getEvent(eventId));
    }

    @PutMapping("/{eventId}")
    public ApiResponse<EventResponse> update(@PathVariable Long eventId,
                                              @Valid @RequestBody CreateEventRequest request) {
        return ApiResponse.ok(eventService.updateEvent(eventId, request));
    }

    @DeleteMapping("/{eventId}")
    public ApiResponse<Void> delete(@PathVariable Long eventId) {
        eventService.deleteEvent(eventId);
        return ApiResponse.ok();
    }

    @PostMapping("/{eventId}/open")
    public ApiResponse<EventResponse> open(@PathVariable Long eventId) {
        return ApiResponse.ok(eventService.openEvent(eventId));
    }
}
