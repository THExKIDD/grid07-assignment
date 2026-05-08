package com.example.assignment.dto;

import com.example.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreatePostRequest(

        @NotNull(message = "Author ID is required")
        String authorId,

        @NotNull(message = "Author type is required")
        AuthorType authorType,

        @NotBlank(message = "Content cannot be empty")
        String content

) {}