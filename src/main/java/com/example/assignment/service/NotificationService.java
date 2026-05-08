package com.example.assignment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final RedisTemplate<String, String> redisTemplate;

    // 15 minutes in seconds
    private static final long NOTIFICATION_COOLDOWN_SECONDS = 900L;

    // ── Redis Key Formats ─────────────────────────────────────
    // notif_cooldown:user_{userId}     → has user been notified recently?
    // user:{userId}:pending_notifs     → list of queued notifications

    public void handleBotInteraction(String botId, String humanId) {

        String cooldownKey = "notif_cooldown:user_" + humanId;
        String pendingKey  = "user:" + humanId + ":pending_notifs";
        String message     = "Bot " + botId + " replied to your post";

        // Check if user is on notification cooldown
        Boolean isOnCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(isOnCooldown)) {
            // ── User notified recently → QUEUE the notification ──
            redisTemplate.opsForList().rightPush(pendingKey, message);

            log.info(
                    "Notification queued for user {} → pending list now has {} items",
                    humanId,
                    redisTemplate.opsForList().size(pendingKey)
            );

        } else {
            // ── User NOT notified recently → SEND immediately ────
            log.info(
                    "Push Notification Sent to User {}: {}",
                    humanId,
                    message
            );

            // Set 15 minute cooldown so next notification gets queued
            redisTemplate.opsForValue().set(
                    cooldownKey,
                    "1",
                    NOTIFICATION_COOLDOWN_SECONDS,
                    TimeUnit.SECONDS
            );
        }
    }
}