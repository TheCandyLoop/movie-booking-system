package com.moviebooking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;

/**
 * Redis-backed seat locks. Each seat is one key: SET key token NX EX ttl.
 * NX makes acquisition atomic (only one customer can win a seat); EX makes
 * abandoned holds disappear on their own. Release uses a Lua script so a
 * customer can only delete a lock they still own.
 */
@Service
public class SeatLockService {

    private static final DefaultRedisScript<Long> RELEASE_IF_OWNER = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public SeatLockService(StringRedisTemplate redis,
                           @Value("${booking.lock-ttl-seconds:300}") long ttlSeconds) {
        this.redis = redis;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    public long ttlSeconds() { return ttl.toSeconds(); }

    private String key(Long showId, String seat) { return "seatlock:" + showId + ":" + seat; }

    /** All-or-nothing: returns a lock token if every seat was acquired, otherwise rolls back and returns empty. */
    public Optional<String> tryLock(Long showId, List<String> seats) {
        String token = UUID.randomUUID().toString();
        List<String> acquired = new ArrayList<>();
        for (String seat : seats) {
            Boolean ok = redis.opsForValue().setIfAbsent(key(showId, seat), token, ttl);
            if (Boolean.TRUE.equals(ok)) {
                acquired.add(seat);
            } else {
                release(showId, acquired, token);
                return Optional.empty();
            }
        }
        return Optional.of(token);
    }

    public boolean ownsAll(Long showId, List<String> seats, String token) {
        List<String> keys = seats.stream().map(s -> key(showId, s)).toList();
        List<String> values = redis.opsForValue().multiGet(keys);
        if (values == null || values.size() != seats.size()) return false;
        return values.stream().allMatch(token::equals);
    }

    public void release(Long showId, Collection<String> seats, String token) {
        for (String seat : seats) {
            redis.execute(RELEASE_IF_OWNER, List.of(key(showId, seat)), token);
        }
    }

    public Set<String> lockedSeats(Long showId, List<String> allSeats) {
        List<String> keys = allSeats.stream().map(s -> key(showId, s)).toList();
        List<String> values = redis.opsForValue().multiGet(keys);
        Set<String> locked = new HashSet<>();
        if (values == null) return locked;
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i) != null) locked.add(allSeats.get(i));
        }
        return locked;
    }
}
