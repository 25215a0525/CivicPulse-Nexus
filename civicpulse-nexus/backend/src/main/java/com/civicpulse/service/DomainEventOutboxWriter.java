package com.civicpulse.service;

import com.civicpulse.entity.DomainEventOutbox;
import com.civicpulse.repository.DomainEventOutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public class DomainEventOutboxWriter {
    private final DomainEventOutboxRepository outbox;
    private final ObjectMapper objectMapper;

    public DomainEventOutboxWriter(DomainEventOutboxRepository outbox, ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    public void enqueueOnce(String eventKey, String topic, String messageKey, String payload) {
        if (!outbox.existsByEventKey(eventKey)) {
            outbox.save(new DomainEventOutbox(eventKey, topic, messageKey, payload));
        }
    }

    public void enqueueOnce(String eventKey, String topic, String messageKey, Object payload) {
        try {
            enqueueOnce(eventKey, topic, messageKey, objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize domain event for topic " + topic + ".", exception);
        }
    }
}
