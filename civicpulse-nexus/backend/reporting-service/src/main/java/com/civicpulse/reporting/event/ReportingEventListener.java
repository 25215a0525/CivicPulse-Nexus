package com.civicpulse.reporting.event;

import com.civicpulse.reporting.service.ReportingEventProcessor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Component
public class ReportingEventListener {
    private static final Logger log = LoggerFactory.getLogger(ReportingEventListener.class);
    private final ReportingEventProcessor processor;

    public ReportingEventListener(ReportingEventProcessor processor) {
        this.processor = processor;
    }

    @KafkaListener(
        topics = {"grievance-filed", "grievance-escalated", "grievance-resolved",
            "certificate-issued", "application-submitted", "welfare-disbursed"},
        groupId = "${spring.kafka.consumer.group-id}")
    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 2000))
    public void consume(ConsumerRecord<String, String> record) {
        Header eventTime = record.headers().lastHeader("eventOccurredAt");
        LocalDateTime occurredAt = eventTime == null ? null
            : LocalDateTime.parse(new String(eventTime.value(), StandardCharsets.UTF_8));
        processor.process(record.topic(), record.key(), record.value(), occurredAt);
    }

    @DltHandler
    public void recover(ConsumerRecord<String, String> record, Exception exception) {
        log.error("Reporting event {} from {} exhausted retries and remains in its dead-letter topic.",
            record.key(), record.topic(), exception);
    }
}
