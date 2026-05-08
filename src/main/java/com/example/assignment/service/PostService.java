package com.example.assignment.service;

import com.example.assignment.dto.CreateCommentRequest;
import com.example.assignment.dto.CreatePostRequest;
import com.example.assignment.dto.LikeRequest;
import com.example.assignment.entity.AuthorType;
import com.example.assignment.entity.Comment;
import com.example.assignment.entity.Post;
import com.example.assignment.repository.CommentRepository;
import com.example.assignment.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final GuardrailService guardrailService;
    private final NotificationService notificationService;

    // ─── CREATE POST ──────────────────────────────────────────
    public Post createPost(CreatePostRequest req) {
        Post post = new Post();
        post.setAuthorId(req.authorId());
        post.setAuthorType(req.authorType());
        post.setContent(req.content());
        return postRepository.save(post);
    }

    // ─── ADD COMMENT ──────────────────────────────────────────
    public Comment addComment(Long postId, CreateCommentRequest req) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException(
                        "Post not found with id: " + postId
                ));

        if (req.authorType() == AuthorType.BOT) {

            // Guardrails
            guardrailService.checkVerticalCap(req.depthLevel());
            guardrailService.checkAndIncrementBotCount(postId);
            guardrailService.checkAndSetCooldown(
                    req.authorId(),
                    post.getAuthorId()
            );
        }

        // Save to PostgreSQL
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(req.authorId());
        comment.setAuthorType(req.authorType());
        comment.setContent(req.content());
        comment.setDepthLevel(req.depthLevel());
        Comment saved = commentRepository.save(comment);

        // Update virality score
        if (req.authorType() == AuthorType.BOT) {
            updateViralityScore(postId, "BOT_REPLY");

            // ── Trigger notification to post owner ────────────
            notificationService.handleBotInteraction(
                    req.authorId(),      // botId
                    post.getAuthorId()   // humanId (post owner)
            );
        } else {
            updateViralityScore(postId, "HUMAN_COMMENT");
        }

        return saved;
    }

    // ─── LIKE POST ────────────────────────────────────────────
    public void likePost(Long postId, LikeRequest req) {
        postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException(
                        "Post not found with id: " + postId
                ));
        updateViralityScore(postId, "HUMAN_LIKE");
    }

    // ─── VIRALITY SCORE ───────────────────────────────────────
    public void updateViralityScore(Long postId, String interactionType) {
        String key = "post:" + postId + ":virality_score";
        long points = switch (interactionType) {
            case "BOT_REPLY"     -> 1L;
            case "HUMAN_LIKE"    -> 20L;
            case "HUMAN_COMMENT" -> 50L;
            default -> 0L;
        };
        redisTemplate.opsForValue().increment(key, points);
        log.info("Virality score for post {} updated by {} points", postId, points);
    }
}