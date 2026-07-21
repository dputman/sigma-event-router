package io.sigmax.eventrouter.api.dto;

/**
 * Acknowledgement returned when an event is accepted (or recognised as a duplicate).
 */
public record EventResponse(String id, String type, String status, String message) {
}
