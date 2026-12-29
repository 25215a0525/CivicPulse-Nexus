package com.civicpulse.reporting.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration
@ConditionalOnProperty(name = "reporting.kafka.topics-enabled", havingValue = "true")
public class KafkaTopicConfig {
    @Bean
    KafkaAdmin.NewTopics milestoneFourEventTopics() {
        return new KafkaAdmin.NewTopics(
            topic("grievance-filed"),
            topic("grievance-escalated"),
            topic("grievance-resolved"),
            topic("certificate-issued"),
            topic("application-submitted"),
            topic("welfare-disbursed"));
    }

    private NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }
}
