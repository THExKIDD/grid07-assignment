package com.example.assignment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "posts")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // normal 1,2,3 for posts (high volume)
    private Long id;

    @Column(name = "author_id",
            nullable = false)
    private String authorId;              // stores UUID as String (works for both User & Bot)

    @Enumerated(EnumType.STRING)          // saves "USER" or "BOT" as text in DB
    @Column(name = "author_type",
            nullable = false)
    private AuthorType authorType;        // was this post made by a USER or BOT?

    @Column(columnDefinition = "TEXT",
            nullable = false)
    private String content;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist                           // runs automatically just before saving to DB
    public void prePersist() {
        this.createdAt = LocalDateTime.now();   // timestamp is always set automatically
    }
}