package com.example.assignment.controller;

import com.example.assignment.dto.*;
import com.example.assignment.entity.Comment;
import com.example.assignment.entity.Post;
import com.example.assignment.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping
    public ResponseEntity<ApiResponse<Post>> createPost(
            @Valid @RequestBody CreatePostRequest req) {
        Post post = postService.createPost(req);
        return ResponseEntity.ok(
                ApiResponse.success(post, "Post created successfully")
        );
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<ApiResponse<Comment>> addComment(
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest req) {
        Comment comment = postService.addComment(postId, req);
        return ResponseEntity.ok(
                ApiResponse.success(comment, "Comment added successfully")
        );
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<ApiResponse<?>> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikeRequest req) {
        postService.likePost(postId, req);
        return ResponseEntity.ok(
                ApiResponse.success("Post liked! Virality score updated.")
        );
    }
}