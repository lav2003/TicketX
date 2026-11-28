package com.ticketx.booking;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketx.catalog.SeatStatusPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeatLockService {

    static final int LOCK_SECONDS = 600;

    private final StringRedisTemplate  redis;
    private final ObjectMapper         mapper;
    private final SeatStatusPublisher  seatStatusPublisher;

    public String lockSeats(Long showId, List<Long> seatIds, Long userId) {
        for (Long seatId : seatIds) {
            String existing = redis.opsForValue().get(seatKey(showId, seatId));
            if (existing != null) {
                throw new SeatAlreadyLockedException(
                        "Seat " + seatId + " is already reserved. Please choose another.");
            }
        }

        Duration ttl = Duration.ofSeconds(LOCK_SECONDS);
        for (Long seatId : seatIds) {
            Boolean set = redis.opsForValue()
                    .setIfAbsent(seatKey(showId, seatId), userId.toString(), ttl);
            if (Boolean.FALSE.equals(set)) {
                seatIds.subList(0, seatIds.indexOf(seatId)).forEach(id -> {
                    redis.delete(seatKey(showId, id));
                    seatStatusPublisher.publish(showId, id, "AVAILABLE");
                });
                throw new SeatAlreadyLockedException(
                        "Seat " + seatId + " was just taken. Please try again.");
            }
            seatStatusPublisher.publish(showId, seatId, "LOCKED");
        }

        String token = UUID.randomUUID().toString();
        LockPayload payload = new LockPayload(token, showId, seatIds, userId);
        try {
            redis.opsForValue().set(
                    tokenKey(token), mapper.writeValueAsString(payload), ttl);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize lock payload", e);
        }

        log.debug("Locked {} seats for user {} on show {} — token {}",
                seatIds.size(), userId, showId, token);
        return token;
    }

    public LockPayload getPayload(String token) {
        String json = redis.opsForValue().get(tokenKey(token));
        if (json == null) {
            throw new LockExpiredException("Seat lock expired or invalid. Please select your seats again.");
        }
        try {
            return mapper.readValue(json, LockPayload.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize lock payload", e);
        }
    }

    /** Release lock AND broadcast AVAILABLE (use when booking is cancelled or lock expires). */
    public void releaseLock(LockPayload payload) {
        payload.seatIds().forEach(id -> {
            redis.delete(seatKey(payload.showId(), id));
            seatStatusPublisher.publish(payload.showId(), id, "AVAILABLE");
        });
        redis.delete(tokenKey(payload.token()));
        log.debug("Released lock token {}", payload.token());
    }

    /** Delete Redis keys only — no AVAILABLE broadcast (use after booking is CONFIRMED/BOOKED). */
    public void releaseLockKeysOnly(LockPayload payload) {
        payload.seatIds().forEach(id -> redis.delete(seatKey(payload.showId(), id)));
        redis.delete(tokenKey(payload.token()));
        log.debug("Cleaned up lock keys for token {}", payload.token());
    }

    private String seatKey(Long showId, Long seatId) {
        return "seat:lock:" + showId + ":" + seatId;
    }

    private String tokenKey(String token) {
        return "booking:lock:" + token;
    }

    public record LockPayload(
            String     token,
            Long       showId,
            List<Long> seatIds,
            Long       userId
    ) {}

    public static class SeatAlreadyLockedException extends RuntimeException {
        public SeatAlreadyLockedException(String msg) { super(msg); }
    }

    public static class LockExpiredException extends RuntimeException {
        public LockExpiredException(String msg) { super(msg); }
    }
}
