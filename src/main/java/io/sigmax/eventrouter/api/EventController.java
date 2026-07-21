package io.sigmax.eventrouter.api;

import io.sigmax.eventrouter.api.dto.EventRequest;
import io.sigmax.eventrouter.api.dto.EventResponse;
import io.sigmax.eventrouter.config.RouterProperties;
import io.sigmax.eventrouter.domain.DeliveryStatus;
import io.sigmax.eventrouter.domain.EventEnvelope;
import io.sigmax.eventrouter.messaging.EventProducer;
import io.sigmax.eventrouter.persistence.EventStateRepository;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inbound HTTP surface: submit events and query their delivery status.
 */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private static final Logger log = LoggerFactory.getLogger(EventController.class);

    private final EventProducer producer;
    private final EventStateRepository stateRepository;
    private final RouterProperties properties;

    public EventController(EventProducer producer,
                           EventStateRepository stateRepository,
                           RouterProperties properties) {
        this.producer = producer;
        this.stateRepository = stateRepository;
        this.properties = properties;
    }

    @PostMapping
    public ResponseEntity<EventResponse> submit(@Valid @RequestBody EventRequest request) {
        String id = UUID.randomUUID().toString();
        Duration ttl = properties.getStatusTtl();

        if (StringUtils.hasText(request.idempotencyKey())) {
            Optional<String> existing = stateRepository.claimIdempotency(request.idempotencyKey(), id, ttl);
            if (existing.isPresent()) {
                log.info("Duplicate submission for idempotency key {} -> event {}",
                        request.idempotencyKey(), existing.get());
                return ResponseEntity.ok(new EventResponse(
                        existing.get(), request.type(), "ALREADY_ACCEPTED", "duplicate idempotency key"));
            }
        }

        stateRepository.initStatus(id, request.type(), ttl);
        EventEnvelope envelope = new EventEnvelope(
                id, request.type(), request.source(), request.payload(), Instant.now());
        producer.publishInbound(envelope);

        log.info("Accepted event {} of type {} from {}", id, request.type(), request.source());
        return ResponseEntity.accepted().body(new EventResponse(
                id, request.type(), DeliveryStatus.PENDING.name(), "event accepted for routing"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<Object, Object>> status(@PathVariable String id) {
        return stateRepository.getStatus(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
