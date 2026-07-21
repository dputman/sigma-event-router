package io.sigmax.eventrouter.persistence;

import io.sigmax.eventrouter.domain.DeliveryStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Durable audit record of an event's terminal routing outcome, stored in MySQL. Unlike the Redis
 * status hash (which expires after {@code router.status-ttl}), the journal is retained.
 */
@Entity
@Table(name = "event_journal", indexes = {
        @Index(name = "idx_event_journal_type", columnList = "type"),
        @Index(name = "idx_event_journal_status", columnList = "status")
})
public class EventJournalEntry {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 128)
    private String type;

    @Column(length = 128)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DeliveryStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "downstream_url", length = 512)
    private String downstreamUrl;

    @Column(name = "last_error", length = 1024)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EventJournalEntry() {
        // for JPA
    }

    public EventJournalEntry(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public String getDownstreamUrl() {
        return downstreamUrl;
    }

    public void setDownstreamUrl(String downstreamUrl) {
        this.downstreamUrl = downstreamUrl;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
