package io.sigmax.eventrouter.persistence;

import io.sigmax.eventrouter.domain.DeliveryStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/**
 * Redis-backed store (Lettuce connection factory) for idempotency claims and per-event delivery
 * status. State is stored as short-lived hashes so the keyspace self-trims.
 */
@Repository
public class EventStateRepository {

    private static final String STATUS_PREFIX = "event:status:";
    private static final String IDEM_PREFIX = "event:idem:";

    private final StringRedisTemplate redis;

    public EventStateRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * Atomically claim an idempotency key for {@code eventId}.
     *
     * @return empty if the key was newly claimed; otherwise the previously stored event id
     */
    public Optional<String> claimIdempotency(String key, String eventId, Duration ttl) {
        Boolean claimed = redis.opsForValue().setIfAbsent(IDEM_PREFIX + key, eventId, ttl);
        if (Boolean.TRUE.equals(claimed)) {
            return Optional.empty();
        }
        return Optional.ofNullable(redis.opsForValue().get(IDEM_PREFIX + key));
    }

    public void initStatus(String id, String type, Duration ttl) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", id);
        fields.put("type", type);
        fields.put("status", DeliveryStatus.PENDING.name());
        fields.put("attempts", "0");
        fields.put("createdAt", Instant.now().toString());
        writeHash(id, fields, ttl);
    }

    public void saveStatus(String id, DeliveryStatus status, int attempts,
                           String downstream, String error, Duration ttl) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("status", status.name());
        fields.put("attempts", Integer.toString(attempts));
        fields.put("downstream", downstream == null ? "" : downstream);
        fields.put("error", error == null ? "" : error);
        fields.put("updatedAt", Instant.now().toString());
        writeHash(id, fields, ttl);
    }

    public Optional<Map<Object, Object>> getStatus(String id) {
        Map<Object, Object> entries = redis.opsForHash().entries(STATUS_PREFIX + id);
        return entries.isEmpty() ? Optional.empty() : Optional.of(entries);
    }

    private void writeHash(String id, Map<String, String> fields, Duration ttl) {
        String key = STATUS_PREFIX + id;
        redis.opsForHash().putAll(key, fields);
        redis.expire(key, ttl);
    }
}
