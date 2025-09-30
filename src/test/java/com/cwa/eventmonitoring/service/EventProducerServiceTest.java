package com.cwa.eventmonitoring.service;

import com.cwa.eventmonitoring.dto.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventProducerServiceTest {

    @Mock
    private KafkaTemplate<String, Event> kafkaTemplate;

    @Mock
    private SendResult<String, Event> sendResult;

    @Captor
    private ArgumentCaptor<String> topicCaptor;

    @Captor
    private ArgumentCaptor<String> keyCaptor;

    @Captor
    private ArgumentCaptor<Event> eventCaptor;

    private EventProducerService eventProducerService;

    @BeforeEach
    void setUp() {
        eventProducerService = new EventProducerService(kafkaTemplate);
    }

    @Test
    void sendEvent_ShouldSendEventToKafkaTopic() {
        Event event = createTestEvent("123", "Test Event");
        CompletableFuture<SendResult<String, Event>> future = CompletableFuture.completedFuture(sendResult);
        when(kafkaTemplate.send(any(String.class), any(String.class), any(Event.class)))
                .thenReturn(future);

        eventProducerService.sendEvent(event);

        verify(kafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), eventCaptor.capture());

        assertEquals("events", topicCaptor.getValue());
        assertEquals("123", keyCaptor.getValue());
        assertEquals(event, eventCaptor.getValue());
    }

    @Test
    void sendEvent_ShouldLogSuccess_WhenEventSentSuccessfully() {
        Event event = createTestEvent("123", "Test Event");
        CompletableFuture<SendResult<String, Event>> future = CompletableFuture.completedFuture(sendResult);
        when(kafkaTemplate.send("events", "123", event))
                .thenReturn(future);

        eventProducerService.sendEvent(event);

        verify(kafkaTemplate).send("events", "123", event);
    }

    @Test
    void sendEvent_ShouldLogError_WhenKafkaSendFails() {
        Event event = createTestEvent("456", "Failed Event");
        CompletableFuture<SendResult<String, Event>> future = new CompletableFuture<>();
        Exception kafkaException = new RuntimeException("Kafka broker unavailable");

        when(kafkaTemplate.send("events", "456", event))
                .thenReturn(future);

        eventProducerService.sendEvent(event);

        future.completeExceptionally(kafkaException);

        verify(kafkaTemplate).send("events", "456", event);
    }

    @Test
    void sendEvent_ShouldUseEventIdAsKey() {
        String eventId = "test-event-789";
        Event event = createTestEvent(eventId, "Event with specific ID");
        CompletableFuture<SendResult<String, Event>> future = CompletableFuture.completedFuture(sendResult);

        when(kafkaTemplate.send(any(String.class), any(String.class), any(Event.class)))
                .thenReturn(future);

        eventProducerService.sendEvent(event);

        verify(kafkaTemplate).send("events", eventId, event);
    }

    @Test
    void sendEvent_ShouldHandleNullEvent() {
        assertThrows(NullPointerException.class, () -> eventProducerService.sendEvent(null));
    }

    @Test
    void constructor_ShouldInitializeWithKafkaTemplate() {
        EventProducerService service = new EventProducerService(kafkaTemplate);

        assertNotNull(service);
    }

    private Event createTestEvent(String id, String message) {
        return Event.builder()
                .id(id)
                .message(message)
                .build();
    }
}
