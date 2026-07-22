package io.sigmax.eventrouter.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Objects;

/**
 * The canonical, serialized-to-JSON representation of an event as it travels over Kafka.
 *
 * <p>Plain immutable class (records are unavailable on the Java 11 target). Record-style accessors
 * ({@code id()}, {@code type()}, ...) are retained so call sites read the same, and Jackson
 * (de)serialization is wired explicitly via {@code @JsonCreator}/{@code @JsonProperty} since those
 * accessors are not JavaBean getters.
 */
public final class EventEnvelope {

    private final String id;
    private final String type;
    private final String source;
    private final JsonNode payload;
    private final Instant occurredAt;

    @JsonCreator
    public EventEnvelope(
            @JsonProperty("id") String id,
            @JsonProperty("type") String type,
            @JsonProperty("source") String source,
            @JsonProperty("payload") JsonNode payload,
            @JsonProperty("occurredAt") Instant occurredAt) {
        this.id = id;
        this.type = type;
        this.source = source;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }

    /** router-assigned unique id */
    @JsonProperty("id")
    public String id() {
        return id;
    }

    /** event type used for routing (e.g. {@code order.created}) */
    @JsonProperty("type")
    public String type() {
        return type;
    }

    /** originating system */
    @JsonProperty("source")
    public String source() {
        return source;
    }

    /** opaque application payload */
    @JsonProperty("payload")
    public JsonNode payload() {
        return payload;
    }

    /** time the router accepted the event */
    @JsonProperty("occurredAt")
    public Instant occurredAt() {
        return occurredAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EventEnvelope)) {
            return false;
        }
        EventEnvelope that = (EventEnvelope) o;
        return Objects.equals(id, that.id)
                && Objects.equals(type, that.type)
                && Objects.equals(source, that.source)
                && Objects.equals(payload, that.payload)
                && Objects.equals(occurredAt, that.occurredAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, source, payload, occurredAt);
    }

    @Override
    public String toString() {
        return "EventEnvelope[id=" + id + ", type=" + type + ", source=" + source
                + ", payload=" + payload + ", occurredAt=" + occurredAt + "]";
    }
}
