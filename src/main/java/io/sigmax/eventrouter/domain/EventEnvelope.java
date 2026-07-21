package io.sigmax.eventrouter.domain;

import java.time.Instant;
import tools.jackson.databind.JsonNode;

/**
 * The canonical, serialized-to-JSON representation of an event as it travels over Kafka.
 *
 * @param id         router-assigned unique id
 * @param type       event type used for routing (e.g. {@code order.created})
 * @param source     originating system
 * @param payload    opaque application payload
 * @param occurredAt time the router accepted the event
 */
public record EventEnvelope(
        String id,
        String type,
        String source,
        JsonNode payload,
        Instant occurredAt) {
}
