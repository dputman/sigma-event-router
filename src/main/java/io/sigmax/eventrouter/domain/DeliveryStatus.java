package io.sigmax.eventrouter.domain;

/**
 * Lifecycle of an event as it moves through the router.
 */
public enum DeliveryStatus {

    /** Accepted over HTTP and published to the inbound topic, not yet routed. */
    PENDING,

    /** Successfully forwarded to a downstream (2xx response). */
    DELIVERED,

    /** A delivery attempt failed; retries may remain. */
    FAILED,

    /** No route is configured for the event type. */
    NO_ROUTE,

    /** All attempts exhausted; forwarded to the dead-letter topic. */
    DEAD_LETTERED
}
