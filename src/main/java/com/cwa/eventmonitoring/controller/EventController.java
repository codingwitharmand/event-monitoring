package com.cwa.eventmonitoring.controller;

import com.cwa.eventmonitoring.dto.Event;
import com.cwa.eventmonitoring.service.EventConsumerService;
import com.cwa.eventmonitoring.service.EventProducerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventConsumerService consumerService;
    private final EventProducerService producerService;

    @PostMapping
    public ResponseEntity<Event> createEvent(@RequestBody Event event) {
        event.setId(UUID.randomUUID().toString());
        event.setTimestamp(LocalDateTime.now());
        producerService.sendEvent(event);
        return ResponseEntity.ok(event);
    }

    @GetMapping
    public ResponseEntity<List<Event>> consumeEvent() {
        return ResponseEntity.ok(consumerService.getRecentEvents());
    }
}
