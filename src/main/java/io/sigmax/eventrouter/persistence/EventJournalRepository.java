package io.sigmax.eventrouter.persistence;

import io.sigmax.eventrouter.domain.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository over the MySQL-backed event journal.
 */
public interface EventJournalRepository extends JpaRepository<EventJournalEntry, String> {

    Page<EventJournalEntry> findByType(String type, Pageable pageable);

    Page<EventJournalEntry> findByStatus(DeliveryStatus status, Pageable pageable);
}
