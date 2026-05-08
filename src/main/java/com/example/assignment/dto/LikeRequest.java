package com.example.assignment.dto;

import jakarta.validation.constraints.NotNull;

public record LikeRequest(

        @NotNull(message = "User ID is required")
        String userId

) {}