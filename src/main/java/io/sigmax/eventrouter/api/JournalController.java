package io.sigmax.eventrouter.api;

import io.sigmax.eventrouter.api.dto.PageResponse;
import io.sigmax.eventrouter.domain.DeliveryStatus;
import io.sigmax.eventrouter.persistence.EventJournalEntry;
import io.sigmax.eventrouter.persistence.EventJournalRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read API over the durable MySQL event journal. Complements the ephemeral Redis status lookup by
 * exposing terminal outcomes that persist beyond the Redis TTL.
 */
@RestController
@RequestMapping("/api/v1/journal")
public class JournalController {

    private final EventJournalRepository repository;

    public JournalController(EventJournalRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public PageResponse<EventJournalEntry> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 200),
                Sort.by(Sort.Direction.DESC, "updatedAt"));

        Page<EventJournalEntry> result;
        if (type != null && !type.isBlank()) {
            result = repository.findByType(type, pageable);
        } else if (status != null) {
            result = repository.findByStatus(status, pageable);
        } else {
            result = repository.findAll(pageable);
        }
        return PageResponse.from(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventJournalEntry> get(@PathVariable String id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
