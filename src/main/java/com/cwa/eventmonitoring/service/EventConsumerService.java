package com.cwa.eventmonitoring.service;

import com.cwa.eventmonitoring.dto.Event;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventConsumerService {

    private final SimpMessagingTemplate messagingTemplate;
    private final ConcurrentLinkedQueue<Event> eventQueue = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE_SIZE = 100;

    @KafkaListener(topics = "events", groupId = "monitoring-group")
    public void consumeEvent(Event event) {
        log.info("Consumed event: {}", event);
        eventQueue.add(event);
        if (eventQueue.size() > MAX_QUEUE_SIZE) {
            eventQueue.poll();
        }
        messagingTemplate.convertAndSend("/topic/events", event);
    }

    public List<Event> getRecentEvents() {
        return new ArrayList<>(eventQueue);
    }
}
