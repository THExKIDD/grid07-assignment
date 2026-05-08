package com.example.assignment.dto;

import com.example.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCommentRequest(

        @NotNull(message = "Author ID is required")
        String authorId,        // if BOT → this is the botId automatically
        // if USER → this is the userId automatically

        @NotNull(message = "Author type is required")
        AuthorType authorType,

        @NotBlank(message = "Content cannot be empty")
        String content,

        @NotNull(message = "Depth level is required")
        Integer depthLevel

) {}