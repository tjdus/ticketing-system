package com.ticket.event.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.event.domain.Event;
import com.ticket.event.domain.EventStatus;
import com.ticket.event.domain.Seat;
import com.ticket.event.dto.request.CreateEventRequest;
import com.ticket.event.dto.response.EventResponse;
import com.ticket.event.repository.EventRepository;
import com.ticket.event.repository.SeatRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EventService {

    private static final String STOCK_KEY_PREFIX = "stock:";

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final StringRedisTemplate redisTemplate;

    public EventService(EventRepository eventRepository, SeatRepository seatRepository,
                        StringRedisTemplate redisTemplate) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        Event event = Event.builder()
                .name(request.name())
                .venue(request.venue())
                .description(request.description())
                .startDate(request.startDate())
                .openAt(request.openAt())
                .totalSeats(request.totalSeats())
                .build();

        Event saved = eventRepository.save(event);

        // 좌석 생성 및 Redis 재고 초기화
        List<Seat> seats = generateSeats(saved.getId(), request.totalSeats());
        seatRepository.saveAll(seats);
        initializeStock(saved.getId(), seats);

        return EventResponse.from(saved);
    }

    @Cacheable(value = "event", key = "#eventId")
    public EventResponse getEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
        return EventResponse.from(event);
    }

    public Page<EventResponse> getEvents(Pageable pageable) {
        return eventRepository.findAll(pageable).map(EventResponse::from);
    }

    public Page<EventResponse> getOpenEvents(Pageable pageable) {
        return eventRepository.findByStatus(EventStatus.OPEN, pageable).map(EventResponse::from);
    }

    @Transactional
    @CacheEvict(value = "event", key = "#eventId")
    public EventResponse updateEvent(Long eventId, CreateEventRequest request) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));

        event.update(request.name(), request.venue(), request.description(),
                request.startDate(), request.openAt(), request.totalSeats());

        return EventResponse.from(event);
    }

    @Transactional
    @CacheEvict(value = "event", key = "#eventId")
    public void deleteEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
        event.cancel();
    }

    @Transactional
    @CacheEvict(value = "event", key = "#eventId")
    public EventResponse openEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
        event.open();
        // 활성 이벤트 목록에 추가 (대기열 스케줄러가 참조)
        redisTemplate.opsForSet().add("active-events", String.valueOf(eventId));
        return EventResponse.from(event);
    }

    private List<Seat> generateSeats(Long eventId, int totalSeats) {
        List<Seat> seats = new ArrayList<>();
        String[] grades = {"VIP", "A", "B", "C"};
        int[] prices = {150000, 110000, 80000, 55000};
        int perGrade = totalSeats / grades.length;

        for (int g = 0; g < grades.length; g++) {
            int count = (g == grades.length - 1) ? totalSeats - perGrade * g : perGrade;
            for (int i = 1; i <= count; i++) {
                seats.add(Seat.builder()
                        .eventId(eventId)
                        .seatNumber(grades[g] + "-" + String.format("%03d", i))
                        .grade(grades[g])
                        .price(prices[g])
                        .build());
            }
        }
        return seats;
    }

    private void initializeStock(Long eventId, List<Seat> seats) {
        // 전체 재고
        redisTemplate.opsForValue().set(STOCK_KEY_PREFIX + eventId, String.valueOf(seats.size()));
        // 좌석별 재고 (파이프라인으로 일괄 설정)
        redisTemplate.executePipelined((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
            for (Seat seat : seats) {
                byte[] key = (STOCK_KEY_PREFIX + eventId + ":" + seat.getId()).getBytes();
                connection.stringCommands().set(key, "1".getBytes());
            }
            return null;
        });
    }
}
