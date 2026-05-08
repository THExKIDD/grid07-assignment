package com.example.assignment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // 1,2,3 for comments (high volume)
    private Long id;

    @Column(name = "post_id",
            nullable = false)
    private Long postId;                  // which post this comment is on

    @Column(name = "author_id",
            nullable = false)
    private String authorId;             // UUID of whoever wrote this (User or Bot)

    @Enumerated(EnumType.STRING)
    @Column(name = "author_type",
            nullable = false)
    private AuthorType authorType;       // USER or BOT

    @Column(columnDefinition = "TEXT",
            nullable = false)
    private String content;

    @Column(name = "depth_level",
            nullable = false)
    private int depthLevel;              // 1 = direct reply, 2 = reply to reply, max = 20

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}