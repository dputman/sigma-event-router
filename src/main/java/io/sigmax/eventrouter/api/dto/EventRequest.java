package io.sigmax.eventrouter.api.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * Inbound event submission body.
 *
 * <p>Plain immutable class (records are unavailable on the Java 11 target); record-style accessors
 * are retained. Bean-validation constraints are declared on the fields, and Jackson binds the
 * request body through the annotated constructor.
 */
public final class EventRequest {

    @NotBlank
    private final String type;

    @NotBlank
    private final String source;

    /**
     * optional caller-supplied key; a repeat submission with the same key returns the original
     * event id instead of enqueuing a duplicate
     */
    private final String idempotencyKey;

    @NotNull
    private final JsonNode payload;

    @JsonCreator
    public EventRequest(
            @JsonProperty("type") String type,
            @JsonProperty("source") String source,
            @JsonProperty("idempotencyKey") String idempotencyKey,
            @JsonProperty("payload") JsonNode payload) {
        this.type = type;
        this.source = source;
        this.idempotencyKey = idempotencyKey;
        this.payload = payload;
    }

    public String type() {
        return type;
    }

    public String source() {
        return source;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public JsonNode payload() {
        return payload;
    }
}
