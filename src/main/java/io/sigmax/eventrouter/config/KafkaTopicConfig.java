package io.sigmax.eventrouter.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares the inbound and dead-letter topics so they are auto-created via {@code KafkaAdmin}
 * on startup (against a broker that permits it).
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic inboundTopic(RouterProperties properties) {
        return TopicBuilder.name(properties.getTopics().getInbound())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic deadLetterTopic(RouterProperties properties) {
        return TopicBuilder.name(properties.getTopics().getDeadletter())
                .partitions(1)
                .replicas(1)
                .build();
    }
}
