package com.cwa.eventmonitoring.service;

import com.cwa.eventmonitoring.dto.Event;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventProducerService {

    private final KafkaTemplate<String, Event> kafkaTemplate;
    private static final String TOPIC = "events";

    public void sendEvent(Event event) {
        log.info("Sending event: {}", event);
        kafkaTemplate.send(TOPIC, event.getId(), event)
                .whenComplete((result, ex) -> {
                    if (Objects.isNull(ex)) {
                        log.info("Event sent successfully: {}", event.getId());
                    } else {
                        log.error("Error sending event: {}", ex.getMessage());
                    }
                });
    }
}
