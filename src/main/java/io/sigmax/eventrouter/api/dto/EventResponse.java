package io.sigmax.eventrouter.api.dto;

/**
 * Acknowledgement returned when an event is accepted (or recognised as a duplicate).
 *
 * <p>Plain class with JavaBean getters (records are unavailable on the Java 11 target) so Jackson
 * serializes it to the same {@code {id,type,status,message}} shape.
 */
public final class EventResponse {

    private final String id;
    private final String type;
    private final String status;
    private final String message;

    public EventResponse(String id, String type, String status, String message) {
        this.id = id;
        this.type = type;
        this.status = status;
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
