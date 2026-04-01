package com.ticket.event.domain;

import com.ticket.common.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Event extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String venue;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private LocalDateTime openAt;

    @Column(nullable = false)
    private int totalSeats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    @Builder
    public Event(String name, String venue, String description,
                 LocalDateTime startDate, LocalDateTime openAt, int totalSeats) {
        this.name = name;
        this.venue = venue;
        this.description = description;
        this.startDate = startDate;
        this.openAt = openAt;
        this.totalSeats = totalSeats;
        this.status = EventStatus.SCHEDULED;
    }

    public void open() {
        this.status = EventStatus.OPEN;
    }

    public void close() {
        this.status = EventStatus.CLOSED;
    }

    public void cancel() {
        this.status = EventStatus.CANCELED;
    }

    public void update(String name, String venue, String description,
                       LocalDateTime startDate, LocalDateTime openAt, int totalSeats) {
        this.name = name;
        this.venue = venue;
        this.description = description;
        this.startDate = startDate;
        this.openAt = openAt;
        this.totalSeats = totalSeats;
    }
}
