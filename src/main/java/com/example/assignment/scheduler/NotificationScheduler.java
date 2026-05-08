package com.example.assignment.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final RedisTemplate<String, String> redisTemplate;

    // ── Runs every 5 minutes ──────────────────────────────────
    // In production this would be 15 min
    // For testing purposes assignment says use 5 min
    @Scheduled(cron = "0 */5 * * * *")
    public void sweepPendingNotifications() {

        log.info("═══ CRON Sweeper running... ═══");

        // Find ALL keys matching "user:*:pending_notifs"
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");

        if (keys == null || keys.isEmpty()) {
            log.info("No pending notifications found.");
            return;
        }

        log.info("Found {} user(s) with pending notifications", keys.size());

        for (String key : keys) {

            // Extract userId from key "user:{userId}:pending_notifs"
            String userId = key.split(":")[1];

            // Get ALL messages from this user's queue
            List<String> notifications =
                    redisTemplate.opsForList().range(key, 0, -1);

            if (notifications == null || notifications.isEmpty()) continue;

            int total = notifications.size();

            // Build the summary message
            // "Bot 123 replied to your post" → extract bot info from first message
            String firstMessage = notifications.get(0);

            String summary;
            if (total == 1) {
                summary = "Summarized Push Notification: " + firstMessage;
            } else {
                summary = "Summarized Push Notification: "
                        + firstMessage
                        + " and [" + (total - 1) + "] others interacted with your posts.";
            }

            // Log the summary
            log.info("User {}: {}", userId, summary);

            // Clear the entire pending list for this user
            redisTemplate.delete(key);

            log.info("Cleared pending notifications for user {}", userId);
        }

        log.info("═══ CRON Sweeper done. ═══");
    }
}