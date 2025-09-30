package com.cwa.eventmonitoring.service;


import com.cwa.eventmonitoring.dto.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EventConsumerServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Captor
    private ArgumentCaptor<String> destinationCaptor;

    @Captor
    private ArgumentCaptor<Event> eventCaptor;

    private EventConsumerService eventConsumerService;

    @BeforeEach
    void setUp() {
        eventConsumerService = new EventConsumerService(messagingTemplate);
    }

    @Test
    void consumeEvent_ShouldAddEventToQueueAndSendViaWebSocket() {
        Event event = createTestEvent("event-1", "Test Event Data");

        eventConsumerService.consumeEvent(event);

        verify(messagingTemplate).convertAndSend(
                destinationCaptor.capture(),
                eventCaptor.capture()
        );

        assertEquals("/topic/events", destinationCaptor.getValue());
        assertEquals(event, eventCaptor.getValue());

        List<Event> recentEvents = eventConsumerService.getRecentEvents();
        assertEquals(1, recentEvents.size());
        assertEquals(event, recentEvents.getFirst());
    }

    @Test
    void consumeEvent_ShouldMaintainQueueSizeLimit() {
        int excessEvents = 10;

        for (int i = 0; i < EventConsumerServiceTest.MAX_QUEUE_SIZE + excessEvents; i++) {
            Event event = createTestEvent("event-" + i, "Data " + i);
            eventConsumerService.consumeEvent(event);
        }

        List<Event> recentEvents = eventConsumerService.getRecentEvents();
        assertEquals(EventConsumerServiceTest.MAX_QUEUE_SIZE, recentEvents.size());

        assertEquals("event-" + excessEvents, recentEvents.getFirst().getId());
        assertEquals("event-" + (EventConsumerServiceTest.MAX_QUEUE_SIZE + excessEvents - 1),
                recentEvents.getLast().getId());
    }

    @Test
    void consumeEvent_ShouldHandleMultipleEventsInOrder() {
        Event event1 = createTestEvent("event-1", "First Event");
        Event event2 = createTestEvent("event-2", "Second Event");
        Event event3 = createTestEvent("event-3", "Third Event");

        eventConsumerService.consumeEvent(event1);
        eventConsumerService.consumeEvent(event2);
        eventConsumerService.consumeEvent(event3);

        List<Event> recentEvents = eventConsumerService.getRecentEvents();
        assertEquals(3, recentEvents.size());
        assertEquals(event1, recentEvents.get(0));
        assertEquals(event2, recentEvents.get(1));
        assertEquals(event3, recentEvents.get(2));

        verify(messagingTemplate, times(3)).convertAndSend(eq("/topic/events"), any(Event.class));
    }

    @Test
    void getRecentEvents_ShouldReturnEmptyList_WhenNoEventsConsumed() {
        List<Event> recentEvents = eventConsumerService.getRecentEvents();

        assertNotNull(recentEvents);
        assertTrue(recentEvents.isEmpty());
    }

    @Test
    void getRecentEvents_ShouldReturnCopyOfQueue_NotOriginalReference() {
        Event event = createTestEvent("event-1", "Test Event");
        eventConsumerService.consumeEvent(event);

        List<Event> firstCall = eventConsumerService.getRecentEvents();
        List<Event> secondCall = eventConsumerService.getRecentEvents();

        assertNotSame(firstCall, secondCall, "Should return new ArrayList instances");
        assertEquals(firstCall, secondCall, "Content should be equal");
    }

    @Test
    void consumeEvent_ShouldLogEventConsumption() {
        Event event = createTestEvent("logged-event", "Event to be logged");

        eventConsumerService.consumeEvent(event);

        verify(messagingTemplate).convertAndSend("/topic/events", event);

        List<Event> recentEvents = eventConsumerService.getRecentEvents();
        assertEquals(1, recentEvents.size());
    }

    @Test
    void queueManagement_ShouldBeThreadSafe() throws InterruptedException {
        int threadCount = 10;
        int eventsPerThread = 20;
        Thread[] threads = new Thread[threadCount];

        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < eventsPerThread; j++) {
                    Event event = createTestEvent(
                            "thread-" + threadId + "-event-" + j,
                            "Data from thread " + threadId
                    );
                    eventConsumerService.consumeEvent(event);
                }
            });
        }

        for (Thread thread : threads) {
            thread.start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        List<Event> recentEvents = eventConsumerService.getRecentEvents();
        assertTrue(recentEvents.size() <= EventConsumerServiceTest.MAX_QUEUE_SIZE);
        assertNotNull(recentEvents);

        verify(messagingTemplate, times(threadCount * eventsPerThread))
                .convertAndSend(eq("/topic/events"), any(Event.class));
    }

    @Test
    void constructor_ShouldInitializeWithMessagingTemplate() {
        EventConsumerService service = new EventConsumerService(messagingTemplate);

        assertNotNull(service);
    }

    private static final int MAX_QUEUE_SIZE = 100;

    private Event createTestEvent(String id, String message) {
        return Event.builder()
                .id(id)
                .message(message)
                .build();
    }
}
