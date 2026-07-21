package io.sigmax.eventrouter.persistence;

import io.sigmax.eventrouter.domain.DeliveryStatus;
import io.sigmax.eventrouter.domain.EventEnvelope;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Upserts a durable journal record when an event reaches a terminal routing outcome.
 */
@Service
public class EventJournalService {

    private final EventJournalRepository repository;

    public EventJournalService(EventJournalRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(EventEnvelope envelope, DeliveryStatus status, int attempts,
                       String downstreamUrl, String lastError) {
        Instant now = Instant.now();
        EventJournalEntry entry = repository.findById(envelope.id())
                .orElseGet(() -> {
                    EventJournalEntry created = new EventJournalEntry(envelope.id());
                    created.setCreatedAt(now);
                    return created;
                });
        entry.setType(envelope.type());
        entry.setSource(envelope.source());
        entry.setStatus(status);
        entry.setAttempts(attempts);
        entry.setDownstreamUrl(downstreamUrl);
        entry.setLastError(lastError);
        entry.setUpdatedAt(now);
        repository.save(entry);
    }
}
