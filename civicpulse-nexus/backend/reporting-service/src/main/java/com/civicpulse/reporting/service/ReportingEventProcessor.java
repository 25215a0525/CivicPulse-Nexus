package com.civicpulse.reporting.service;

import com.civicpulse.reporting.entity.ReportingEvent;
import com.civicpulse.reporting.repository.ReportingEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportingEventProcessor {
    private final ReportingEventRepository events;
    private final ObjectMapper objectMapper;

    public ReportingEventProcessor(ReportingEventRepository events, ObjectMapper objectMapper) {
        this.events = events;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void process(String topic, String key, String payload) {
        process(topic, key, payload, null);
    }

    @Transactional
    public void process(String topic, String key, String payload, LocalDateTime occurredAtHeader) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("Reporting events require a Kafka message key.");
        String eventKey = topic + ":" + key;
        if (events.existsByEventKey(eventKey)) return;

        ReportingEvent event = switch (topic) {
            case "grievance-filed" -> jsonEvent(topic, eventKey, payload, "createdAt", null);
            case "grievance-escalated" -> jsonEvent(topic, eventKey, payload, "escalatedAt", null);
            case "application-submitted" -> jsonEvent(topic, eventKey, payload, "submittedAt", null);
            case "welfare-disbursed" -> jsonEvent(topic, eventKey, payload, "paidAt", "amount");
            case "grievance-resolved" -> resolvedEvent(eventKey, payload, occurredAtHeader);
            case "certificate-issued" -> certificateEvent(eventKey, payload, occurredAtHeader);
            default -> throw new IllegalArgumentException("Unsupported reporting topic: " + topic);
        };
        events.saveAndFlush(event);
    }

    private ReportingEvent jsonEvent(String topic, String eventKey, String payload, String timeField,
                                     String amountField) {
        try {
            JsonNode json = objectMapper.readTree(payload);
            LocalDateTime occurredAt = LocalDateTime.parse(requiredText(json, timeField));
            String department = textOrNull(json, "department");
            JsonNode amountNode = amountField == null ? null : json.get(amountField);
            if (amountField != null && (amountNode == null || !amountNode.isNumber())) {
                throw new IllegalArgumentException("Missing or invalid " + amountField + " in event payload.");
            }
            BigDecimal amount = amountNode == null ? null : amountNode.decimalValue();
            return new ReportingEvent(eventKey, topic, occurredAt, department, amount, null, null);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid " + topic + " event payload.", exception);
        }
    }

    private ReportingEvent resolvedEvent(String eventKey, String payload, LocalDateTime occurredAt) {
        int hoursSeparator = payload.lastIndexOf(':');
        int slaSeparator = hoursSeparator < 0 ? -1 : payload.lastIndexOf(':', hoursSeparator - 1);
        int departmentSeparator = slaSeparator < 0 ? -1 : payload.indexOf(':');
        if (departmentSeparator < 0 || slaSeparator <= departmentSeparator || hoursSeparator <= slaSeparator)
            throw new IllegalArgumentException("Invalid grievance-resolved event payload.");
        try {
            String department = payload.substring(departmentSeparator + 1, slaSeparator);
            boolean withinSla = Boolean.parseBoolean(payload.substring(slaSeparator + 1, hoursSeparator));
            long hours = Long.parseLong(payload.substring(hoursSeparator + 1));
            if (!"true".equals(payload.substring(slaSeparator + 1, hoursSeparator))
                && !"false".equals(payload.substring(slaSeparator + 1, hoursSeparator))) {
                throw new IllegalArgumentException("Invalid SLA flag.");
            }
            if (hours < 0) throw new IllegalArgumentException("Resolution hours cannot be negative.");
            return new ReportingEvent(eventKey, "grievance-resolved",
                occurredAt == null ? LocalDateTime.now() : occurredAt,
                department, null, withinSla, hours);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid grievance-resolved event payload.", exception);
        }
    }

    private ReportingEvent certificateEvent(String eventKey, String payload, LocalDateTime occurredAt) {
        int feeSeparator = payload.lastIndexOf(':');
        if (feeSeparator <= 0) throw new IllegalArgumentException("Invalid certificate-issued event payload.");
        try {
            BigDecimal fee = new BigDecimal(payload.substring(feeSeparator + 1));
            if (fee.signum() < 0) throw new IllegalArgumentException("Certificate fee cannot be negative.");
            return new ReportingEvent(eventKey, "certificate-issued",
                occurredAt == null ? LocalDateTime.now() : occurredAt,
                null, fee, null, null);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid certificate-issued fee.", exception);
        }
    }

    private String requiredText(JsonNode json, String field) {
        String value = textOrNull(json, field);
        return Objects.requireNonNull(value, "Missing " + field + " in event payload.");
    }

    private String textOrNull(JsonNode json, String field) {
        JsonNode value = json.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }
}
