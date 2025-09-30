package com.cwa.eventmonitoring.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Event {

    private String id;
    private String eventType;
    private String source;
    private String message;
    private LocalDateTime timestamp;
    private String severity;
}
