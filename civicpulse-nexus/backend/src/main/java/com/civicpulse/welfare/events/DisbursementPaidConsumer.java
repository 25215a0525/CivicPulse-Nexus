package com.civicpulse.welfare.events;

import com.civicpulse.welfare.service.BudgetService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "welfare.kafka.enabled", havingValue = "true")
public class DisbursementPaidConsumer {
    private static final Logger log = LoggerFactory.getLogger(DisbursementPaidConsumer.class);
    private final BudgetService budgets;

    public DisbursementPaidConsumer(BudgetService budgets) { this.budgets = budgets; }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 2000))
    @KafkaListener(topics = "welfare.disbursement.paid", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(DisbursementPaidEvent event) {
        budgets.recordDisbursementExpense(event);
    }

    @DltHandler
    public void recover(DisbursementPaidEvent event) {
        log.error("Paid disbursement event exhausted retries; event remains available in the DLT: {}",
            event == null ? "unknown" : event.reference());
    }
}
