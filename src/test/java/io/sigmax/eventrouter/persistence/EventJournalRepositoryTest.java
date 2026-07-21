package io.sigmax.eventrouter.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.sigmax.eventrouter.domain.DeliveryStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/**
 * Verifies the JPA mapping and derived queries against an embedded database (H2 stands in for MySQL
 * so the build needs no running server).
 */
@DataJpaTest
class EventJournalRepositoryTest {

    @Autowired
    private EventJournalRepository repository;

    private EventJournalEntry entry(String id, String type, DeliveryStatus status) {
        EventJournalEntry entry = new EventJournalEntry(id);
        entry.setType(type);
        entry.setSource("test-svc");
        entry.setStatus(status);
        entry.setAttempts(1);
        entry.setDownstreamUrl("http://downstream.local/hook");
        entry.setCreatedAt(Instant.EPOCH);
        entry.setUpdatedAt(Instant.EPOCH);
        return entry;
    }

    @Test
    void persistsAndReadsBackById() {
        repository.save(entry("evt-1", "order.created", DeliveryStatus.DELIVERED));

        assertThat(repository.findById("evt-1")).hasValueSatisfying(found -> {
            assertThat(found.getType()).isEqualTo("order.created");
            assertThat(found.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        });
    }

    @Test
    void filtersByTypeAndStatus() {
        repository.save(entry("evt-1", "order.created", DeliveryStatus.DELIVERED));
        repository.save(entry("evt-2", "order.created", DeliveryStatus.DEAD_LETTERED));
        repository.save(entry("evt-3", "user.signup", DeliveryStatus.DELIVERED));

        Page<EventJournalEntry> byType = repository.findByType("order.created", PageRequest.of(0, 10));
        assertThat(byType.getTotalElements()).isEqualTo(2);

        Page<EventJournalEntry> byStatus = repository.findByStatus(DeliveryStatus.DELIVERED, PageRequest.of(0, 10));
        assertThat(byStatus.getTotalElements()).isEqualTo(2);
    }
}
