package com.civicpulse.welfare.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.civicpulse.welfare.repository.DisbursementOutboxRepository;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.data.domain.PageRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "welfare.kafka.enabled", havingValue = "true")
public class DisbursementEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(DisbursementEventPublisher.class);
    private final KafkaTemplate<String, DisbursementPaidEvent> kafkaTemplate;
    private final DisbursementOutboxRepository outbox;
    private final ObjectMapper objectMapper;

    public DisbursementEventPublisher(KafkaTemplate<String, DisbursementPaidEvent> kafkaTemplate,
                                      DisbursementOutboxRepository outbox, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${welfare.kafka.outbox-delay-ms:2000}")
    public void publishCommittedEvents() {
        var records = outbox.findByPublishedAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            LocalDateTime.now(), PageRequest.of(0, 20));
        for (var record : records) {
            try {
                DisbursementPaidEvent event = objectMapper.readValue(record.getPayload(), DisbursementPaidEvent.class);
                kafkaTemplate.send("welfare.disbursement.paid", record.getMessageKey(), event)
                    .get(10, TimeUnit.SECONDS);
                record.markPublished(LocalDateTime.now());
                outbox.save(record);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | java.io.IOException exception) {
                log.error("Failed to publish committed disbursement outbox record {}", record.getId(), exception);
                record.markFailed(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage(),
                    LocalDateTime.now().plusSeconds(2));
                outbox.save(record);
            }
        }
    }
}
