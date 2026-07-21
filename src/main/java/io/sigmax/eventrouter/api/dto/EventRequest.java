package io.sigmax.eventrouter.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

/**
 * Inbound event submission body.
 *
 * @param idempotencyKey optional caller-supplied key; a repeat submission with the same key returns
 *                       the original event id instead of enqueuing a duplicate
 */
public record EventRequest(
        @NotBlank String type,
        @NotBlank String source,
        String idempotencyKey,
        @NotNull JsonNode payload) {
}
