package io.sigmax.eventrouter.routing;

import io.micrometer.core.instrument.MeterRegistry;
import io.sigmax.eventrouter.config.RouterProperties;
import io.sigmax.eventrouter.domain.DeliveryStatus;
import io.sigmax.eventrouter.domain.EventEnvelope;
import io.sigmax.eventrouter.messaging.EventProducer;
import io.sigmax.eventrouter.persistence.EventJournalService;
import io.sigmax.eventrouter.persistence.EventStateRepository;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Core routing logic: look up a downstream by event type, attempt delivery with bounded retries,
 * persist the outcome in Redis, and dead-letter events that cannot be delivered.
 */
@Service
public class EventRoutingService {

    private static final Logger log = LoggerFactory.getLogger(EventRoutingService.class);

    private final RouterProperties properties;
    private final DownstreamClient downstreamClient;
    private final EventStateRepository stateRepository;
    private final EventJournalService journalService;
    private final EventProducer producer;
    private final MeterRegistry meterRegistry;
    private final Map<String, String> routeTable;

    public EventRoutingService(RouterProperties properties,
                               DownstreamClient downstreamClient,
                               EventStateRepository stateRepository,
                               EventJournalService journalService,
                               EventProducer producer,
                               MeterRegistry meterRegistry) {
        this.properties = properties;
        this.downstreamClient = downstreamClient;
        this.stateRepository = stateRepository;
        this.journalService = journalService;
        this.producer = producer;
        this.meterRegistry = meterRegistry;
        this.routeTable = new HashMap<>();
        for (RouterProperties.Route route : properties.getRoutes()) {
            routeTable.put(route.getType(), route.getUrl());
        }
    }

    public void route(EventEnvelope envelope) {
        Duration ttl = properties.getStatusTtl();
        String url = routeTable.get(envelope.type());

        if (url == null) {
            log.warn("No route configured for event type {} (event {})", envelope.type(), envelope.id());
            String reason = "no route for type " + envelope.type();
            stateRepository.saveStatus(envelope.id(), DeliveryStatus.NO_ROUTE, 0, null, reason, ttl);
            journalService.record(envelope, DeliveryStatus.NO_ROUTE, 0, null, reason);
            count("no_route");
            return;
        }

        int maxAttempts = properties.getDownstream().getMaxAttempts();
        String lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                int code = downstreamClient.deliver(url, envelope);
                if (code >= 200 && code < 300) {
                    stateRepository.saveStatus(envelope.id(), DeliveryStatus.DELIVERED, attempt, url, null, ttl);
                    journalService.record(envelope, DeliveryStatus.DELIVERED, attempt, url, null);
                    count("delivered");
                    log.info("Delivered event {} to {} on attempt {}", envelope.id(), url, attempt);
                    return;
                }
                lastError = "downstream responded HTTP " + code;
            } catch (Exception e) {
                lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            log.warn("Attempt {}/{} failed for event {} -> {}: {}",
                    attempt, maxAttempts, envelope.id(), url, lastError);
            stateRepository.saveStatus(envelope.id(), DeliveryStatus.FAILED, attempt, url, lastError, ttl);
        }

        producer.publishDeadLetter(envelope);
        stateRepository.saveStatus(envelope.id(), DeliveryStatus.DEAD_LETTERED, maxAttempts, url, lastError, ttl);
        journalService.record(envelope, DeliveryStatus.DEAD_LETTERED, maxAttempts, url, lastError);
        count("dead_lettered");
    }

    private void count(String result) {
        meterRegistry.counter("router.events", "result", result).increment();
    }
}
