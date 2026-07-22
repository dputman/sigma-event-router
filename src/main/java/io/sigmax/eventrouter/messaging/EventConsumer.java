package io.sigmax.eventrouter.messaging;

import io.sigmax.eventrouter.domain.EventEnvelope;
import io.sigmax.eventrouter.routing.EventRoutingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Consumes the inbound topic and hands each event to the routing service.
 */
@Component
public class EventConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);

    private final ObjectMapper objectMapper;
    private final EventRoutingService routingService;

    public EventConsumer(ObjectMapper objectMapper, EventRoutingService routingService) {
        this.objectMapper = objectMapper;
        this.routingService = routingService;
    }

    @KafkaListener(
            topics = "${router.topics.inbound}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void onInbound(String message) {
        EventEnvelope envelope;
        try {
            envelope = objectMapper.readValue(message, EventEnvelope.class);
        } catch (JacksonException e) {
            // Poison message: cannot be parsed, so it can never be routed. Drop and move on.
            log.error("Discarding unparseable inbound message: {}", e.getMessage());
            return;
        }
        routingService.route(envelope);
    }
}
