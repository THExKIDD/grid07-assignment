# Instagram Post,Like,Comment Simulator with Redis and docker(Multithreaded)

## Tech Stack
- Java 17
- Spring Boot 3.5.14
- PostgreSQL 15 (Docker)
- Redis 7 (Docker)
- Spring Data Redis (Lettuce)
- Hibernate 6 / JPA
- Lombok

---

## How to Run

### Prerequisites
- Java 17+
- Docker Desktop
- Maven

### Step 1 — Start Databases
```bash
docker-compose up -d
```

### Step 2 — Run the App
```bash
mvn spring-boot:run
```

App runs on: `http://localhost:8080`

---

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/posts` | Create a new post |
| POST | `/api/posts/{postId}/comments` | Add a comment to a post |
| POST | `/api/posts/{postId}/like` | Like a post |

### Request Bodies

**Create Post:**
```json
{
  "authorId": "user-uuid",
  "authorType": "USER",
  "content": "Post content here"
}
```

**Add Comment:**
```json
{
  "authorId": "bot-uuid",
  "authorType": "BOT",
  "content": "Comment content",
  "depthLevel": 1
}
```

**Like Post:**
```json
{
  "userId": "user-uuid"
}
```

### Response Format
All endpoints return:
```json
{
  "success": true,
  "message": "Operation message",
  "data": {}
}
```

---

## Phase 2 — Redis Guardrails

### Virality Score
Every interaction updates a Redis key in real-time:
- Bot Reply → +1 point
- Human Like → +20 points
- Human Comment → +50 points

Key format: `post:{id}:virality_score`

### Atomic Locks — Thread Safety

#### 1. Horizontal Cap (Max 100 bot replies per post)
The check and increment are combined into a **single Lua script**
executed atomically on the Redis server:

```lua
local current = redis.call('GET', KEYS[1])
local count = tonumber(current) or 0
if count >= tonumber(ARGV[1]) then
    return -1
end
return redis.call('INCR', KEYS[1])
```

This guarantees that even with 200 concurrent requests,
the counter stops at exactly 100. No two threads can
interleave between the check and the increment because
Redis executes Lua scripts as a single atomic operation.

#### 2. Vertical Cap (Max depth 20)
Simple check before saving — if `depthLevel > 20`,
request is rejected with 429.

#### 3. Cooldown Cap (Bot cannot hit same human twice in 10 min)
Uses Redis `SET NX EX` (setIfAbsent) — atomic by design.
First request sets the key with 10 min TTL.
Any subsequent request within 10 min finds the key
and gets rejected with 429.

Key format: `cooldown:bot_{botId}:human_{humanId}`

---

## Phase 3 — Notification Engine

### Redis Throttler
When a bot interacts with a user's post:
- If user notified in last 15 min → push to Redis List
- If not → log immediately + set 15 min cooldown

### CRON Sweeper
Runs every 5 minutes. Scans all pending notification
lists, logs a summarized message, then clears the list.

---

## Phase 4 — Corner Cases

### Race Condition Protection
200 concurrent bot requests → Redis Lua script guarantees
exactly 100 are accepted. PostgreSQL only receives commits
that passed Redis guardrails.

### Statelessness
Zero Java memory state. No HashMaps, no static variables.
All state lives in Redis.

### Data Integrity
Redis is the gatekeeper. PostgreSQL only gets written to
after all Redis checks pass successfully.
