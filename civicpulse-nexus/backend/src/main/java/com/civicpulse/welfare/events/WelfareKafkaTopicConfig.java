package com.civicpulse.welfare.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "welfare.kafka.enabled", havingValue = "true")
public class WelfareKafkaTopicConfig {
    @Bean
    NewTopic welfareDisbursementPaidTopic(
        @Value("${welfare.kafka.topic-partitions:3}") int partitions,
        @Value("${welfare.kafka.topic-replication-factor:1}") short replicationFactor
    ) {
        return TopicBuilder.name("welfare.disbursement.paid")
            .partitions(partitions)
            .replicas(replicationFactor)
            .build();
    }
}
