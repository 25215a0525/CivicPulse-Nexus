package com.civicpulse.event;

import com.civicpulse.repository.DomainEventOutboxRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.KafkaException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
    name = "civicpulse.kafka.domain-events.publisher-enabled",
    havingValue = "true",
    matchIfMissing = true)
public class DomainEventOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(DomainEventOutboxPublisher.class);
    private final KafkaTemplate<String, String> kafka;
    private final DomainEventOutboxRepository outbox;

    public DomainEventOutboxPublisher(
        @Qualifier("domainEventKafkaTemplate") KafkaTemplate<String, String> kafka,
        DomainEventOutboxRepository outbox) {
        this.kafka = kafka;
        this.outbox = outbox;
    }

    @Scheduled(fixedDelayString = "${civicpulse.kafka.domain-events.outbox-delay-ms:2000}")
    @Transactional
    public void publishCommittedEvents() {
        var records = outbox.findPending(LocalDateTime.now(), PageRequest.of(0, 20));
        for (var record : records) {
            try {
                LocalDateTime occurredAt = record.getCreatedAt() == null
                    ? LocalDateTime.now() : record.getCreatedAt();
                var headers = new RecordHeaders().add("eventOccurredAt",
                    occurredAt.toString().getBytes(StandardCharsets.UTF_8));
                var message = new ProducerRecord<String, String>(record.getTopic(), null,
                    occurredAt.toInstant(ZoneOffset.UTC).toEpochMilli(), record.getMessageKey(),
                    record.getPayload(), headers);
                kafka.send(message)
                    .get(10, TimeUnit.SECONDS);
                record.markPublished(LocalDateTime.now());
                outbox.save(record);
                log.info("Published event {} to topic {}", record.getEventKey(), record.getTopic());
            } catch (InterruptedException exception) {
                log.warn("Interrupted while publishing domain event {}", record.getEventKey(), exception);
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | KafkaException exception) {
                log.error("Failed to publish domain event {}", record.getEventKey(), exception);
                String message = exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage();
                record.markFailed(message, LocalDateTime.now().plusSeconds(5));
                outbox.save(record);
            }
        }
    }
}
