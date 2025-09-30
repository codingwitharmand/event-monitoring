package com.cwa.eventmonitoring.controller;

import com.cwa.eventmonitoring.dto.Event;
import com.cwa.eventmonitoring.service.EventConsumerService;
import com.cwa.eventmonitoring.service.EventProducerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EventControllerTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoSpyBean
    private EventConsumerService consumerService;

    @MockitoSpyBean
    private EventProducerService producerService;

    private String getBaseUrl() {
        return "http://localhost:" + port + "/api/events";
    }

    @Test
    void createEvent_ShouldReturnEventWithGeneratedIdAndTimestamp() {
        Event inputEvent = Event.builder()
                .message("Test Event Message")
                .build();

        ResponseEntity<Event> response = restTemplate.postForEntity(
                getBaseUrl(), inputEvent, Event.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        Event responseEvent = response.getBody();
        assertNotNull(responseEvent.getId());
        assertNotNull(responseEvent.getTimestamp());
        assertEquals("Test Event Message", responseEvent.getMessage());

        verify(producerService).sendEvent(any(Event.class));
    }

    @Test
    void createEvent_ShouldOverwriteExistingIdAndTimestamp() {
        Event inputEvent = Event.builder()
                .id("custom-id")
                .timestamp(LocalDateTime.of(2023, 1, 1, 10, 0))
                .message("Test Message")
                .build();

        ResponseEntity<Event> response = restTemplate.postForEntity(
                getBaseUrl(), inputEvent, Event.class);

        Event responseEvent = response.getBody();
        assertNotNull(responseEvent);
        assertNotEquals("custom-id", responseEvent.getId());
        assertNotEquals(LocalDateTime.of(2023, 1, 1, 10, 0), responseEvent.getTimestamp());
        assertEquals("Test Message", responseEvent.getMessage());
    }

    @Test
    void getEvents_ShouldReturnEventsFromConsumerService() {
        List<Event> mockEvents = Arrays.asList(
                Event.builder().id("1").timestamp(LocalDateTime.now()).message("Event 1").build(),
                Event.builder().id("2").timestamp(LocalDateTime.now()).message("Event 2").build()
        );

        when(consumerService.getRecentEvents()).thenReturn(mockEvents);

        ResponseEntity<Event[]> response = restTemplate.getForEntity(getBaseUrl(), Event[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().length);
        assertEquals("Event 1", response.getBody()[0].getMessage());

        verify(consumerService).getRecentEvents();
    }

    @Test
    void getEvents_ShouldReturnEmptyArrayWhenNoEvents() {
        when(consumerService.getRecentEvents()).thenReturn(List.of());

        ResponseEntity<Event[]> response = restTemplate.getForEntity(getBaseUrl(), Event[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, response.getBody().length);
    }

    @Test
    void createEvent_ShouldHandleInvalidHttpMethod() {
        Event event = Event.builder().message("test").build();
        HttpEntity<Event> request = new HttpEntity<>(event);

        ResponseEntity<String> response = restTemplate.exchange(
                getBaseUrl(), HttpMethod.PUT, request, String.class);

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
    }

    @Test
    void createEvent_ShouldGenerateValidUUID() {
        Event inputEvent = Event.builder()
                .message("UUID Test")
                .build();

        ResponseEntity<Event> response = restTemplate.postForEntity(
                getBaseUrl(), inputEvent, Event.class);

        Event responseEvent = response.getBody();
        assertNotNull(responseEvent);
        assertDoesNotThrow(() -> UUID.fromString(responseEvent.getId()));
    }

    @Test
    void createEvent_ShouldSetCurrentTimestamp() {
        Event inputEvent = Event.builder()
                .message("Timestamp Test")
                .build();
        LocalDateTime beforeCall = LocalDateTime.now();

        ResponseEntity<Event> response = restTemplate.postForEntity(
                getBaseUrl(), inputEvent, Event.class);

        LocalDateTime afterCall = LocalDateTime.now();
        Event responseEvent = response.getBody();

        assertNotNull(responseEvent);
        assertNotNull(responseEvent.getTimestamp());
        assertFalse(responseEvent.getTimestamp().isBefore(beforeCall));
        assertFalse(responseEvent.getTimestamp().isAfter(afterCall.plusSeconds(1)));
    }

    @Test
    void createEventMultipleTimes_ShouldGenerateUniqueIds() {
        Event event1 = Event.builder().message("Event 1").build();
        Event event2 = Event.builder().message("Event 2").build();

        ResponseEntity<Event> response1 = restTemplate.postForEntity(getBaseUrl(), event1, Event.class);
        ResponseEntity<Event> response2 = restTemplate.postForEntity(getBaseUrl(), event2, Event.class);

        assertNotNull(response1.getBody());
        assertNotNull(response2.getBody());
        String id1 = response1.getBody().getId();
        String id2 = response2.getBody().getId();

        assertNotEquals(id1, id2);
    }

    @Test
    void getEvents_AfterProducingEvents_ShouldReturnStoredEvents() {
        Event producedEvent = Event.builder()
                .id("test-id")
                .timestamp(LocalDateTime.now())
                .message("Produced Event")
                .build();

        when(consumerService.getRecentEvents()).thenReturn(List.of(producedEvent));

        restTemplate.postForEntity(getBaseUrl(), Event.builder().message("dummy").build(), Event.class);

        ResponseEntity<Event[]> response = restTemplate.getForEntity(getBaseUrl(), Event[].class);

        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().length);
        assertEquals("Produced Event", response.getBody()[0].getMessage());

        verify(producerService, atLeastOnce()).sendEvent(any(Event.class));
        verify(consumerService, atLeastOnce()).getRecentEvents();
    }
}
