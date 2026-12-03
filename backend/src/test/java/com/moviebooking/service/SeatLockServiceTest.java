package com.moviebooking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SeatLockServiceTest {

    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> ops;
    SeatLockService service;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(ops);
        service = new SeatLockService(redis, 300);
    }

    @Test
    void locksAllSeatsWhenFree() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        Optional<String> token = service.tryLock(1L, List.of("A1", "A2"));
        assertTrue(token.isPresent());
        verify(ops, times(2)).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void failsWhenAnySeatAlreadyLocked() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true, false);
        assertTrue(service.tryLock(1L, List.of("A1", "A2")).isEmpty());
    }

    @Test
    void ownershipRequiresMatchingToken() {
        when(ops.multiGet(any())).thenReturn(List.of("tok", "tok"));
        assertTrue(service.ownsAll(1L, List.of("A1", "A2"), "tok"));
        assertFalse(service.ownsAll(1L, List.of("A1", "A2"), "other"));
    }
}
