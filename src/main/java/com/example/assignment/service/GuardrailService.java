package com.example.assignment.service;

import com.example.assignment.exceptions.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class GuardrailService {

    private final RedisTemplate<String, String> redisTemplate;

    // ── Constants ────────────────────────────────────────────
    private static final long MAX_BOT_REPLIES   = 100L;
    private static final int  MAX_DEPTH         = 20;
    private static final long COOLDOWN_SECONDS  = 600L; // 10 minutes

    // ── Lua Script ───────────────────────────────────────────
    // This entire check+increment runs as ONE atomic operation in Redis
    // No two threads can ever interleave between the check and increment
    private static final String ATOMIC_BOT_INCREMENT_SCRIPT = """
            local current = redis.call('GET', KEYS[1])
            local count = tonumber(current) or 0
            if count >= tonumber(ARGV[1]) then
                return -1
            end
            return redis.call('INCR', KEYS[1])
            """;

    // ── 1. HORIZONTAL CAP ────────────────────────────────────
    // Atomically checks AND increments bot count in one Redis operation
    // If count >= 100 → returns -1 → we throw 429
    public void checkAndIncrementBotCount(Long postId) {
        String key = "post:" + postId + ":bot_count";

        Long result = redisTemplate.execute(
                new DefaultRedisScript<>(ATOMIC_BOT_INCREMENT_SCRIPT, Long.class),
                Collections.singletonList(key),
                String.valueOf(MAX_BOT_REPLIES)
        );

        if (result == null || result == -1L) {
            log.warn("Horizontal cap reached for post {}", postId);
            throw new TooManyRequestsException(
                    "Bot reply limit of 100 reached for post " + postId
            );
        }

        log.info("Bot count for post {} is now {}", postId, result);
    }

    // ── 2. VERTICAL CAP ──────────────────────────────────────
    // Simple check — if depth > 20, reject
    public void checkVerticalCap(Integer depthLevel) {
        if (depthLevel > MAX_DEPTH) {
            log.warn("Vertical cap exceeded — depth level {}", depthLevel);
            throw new TooManyRequestsException(
                    "Max comment depth of " + MAX_DEPTH + " exceeded. " +
                            "Received depth: " + depthLevel
            );
        }
    }

    // ── 3. COOLDOWN CAP ──────────────────────────────────────
    // A bot cannot interact with the same human more than once per 10 minutes
    // Redis key: cooldown:bot_{botId}:human_{humanId}  TTL = 10 min
    public void checkAndSetCooldown(String botId, String humanId) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;

        // setIfAbsent = SET key value NX EX ttl
        // Returns true if key was set (first time) → allow
        // Returns false if key already exists → block
        Boolean wasSet = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", COOLDOWN_SECONDS, TimeUnit.SECONDS);

        if (Boolean.FALSE.equals(wasSet)) {
            log.warn("Cooldown active for bot {} on human {}", botId, humanId);
            throw new TooManyRequestsException(
                    "Bot " + botId + " is on cooldown. " +
                            "Cannot interact with this user for 10 minutes."
            );
        }

        log.info("Cooldown set for bot {} on human {}", botId, humanId);
    }

    // ── HELPER: Get current bot count (for debugging/info) ───
    public long getBotCount(Long postId) {
        String key = "post:" + postId + ":bot_count";
        String val = redisTemplate.opsForValue().get(key);
        return val == null ? 0L : Long.parseLong(val);
    }
}