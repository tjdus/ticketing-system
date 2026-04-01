package com.ticket.ticketing.kafka;

import com.ticket.common.event.ReservationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationEventProducer {

    static final String TOPIC = "ticket.reserved";

    private final KafkaTemplate<String, ReservationEvent> kafkaTemplate;

    public void publish(ReservationEvent event) {
        kafkaTemplate.send(TOPIC, String.valueOf(event.reservationId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka] ticket.reserved 발행 실패 reservationId={}", event.reservationId(), ex);
                    } else {
                        log.info("[Kafka] ticket.reserved 발행 완료 reservationId={} offset={}",
                                event.reservationId(), result.getRecordMetadata().offset());
                    }
                });
    }
}
