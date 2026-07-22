package io.sigmax.eventrouter.messaging;

import io.sigmax.eventrouter.config.RouterProperties;
import io.sigmax.eventrouter.domain.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Publishes event envelopes to Kafka. Events are keyed by id so all activity for one event lands on
 * the same partition and preserves ordering.
 */
@Component
public class EventProducer {

    private static final Logger log = LoggerFactory.getLogger(EventProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RouterProperties properties;

    public EventProducer(KafkaTemplate<String, String> kafkaTemplate,
                         ObjectMapper objectMapper,
                         RouterProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void publishInbound(EventEnvelope envelope) {
        send(properties.getTopics().getInbound(), envelope);
    }

    public void publishDeadLetter(EventEnvelope envelope) {
        log.warn("Dead-lettering event {} of type {}", envelope.id(), envelope.type());
        send(properties.getTopics().getDeadletter(), envelope);
    }

    private void send(String topic, EventEnvelope envelope) {
        String message;
        try {
            // Jackson 2's writeValueAsString throws a checked JsonProcessingException (unlike the
            // unchecked Jackson 3 variant this was ported from).
            message = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize event " + envelope.id(), e);
        }
        kafkaTemplate.send(topic, envelope.id(), message);
    }
}
