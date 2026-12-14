package com.loay.engine.dto.request;

import com.loay.engine.entity.enums.PostStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdatePostRequest(
        @NotBlank(message = "Post title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @NotBlank(message = "Post content is required")
        String content,

        @NotNull(message = "Post status is required")
        PostStatus status,

        Set<@NotBlank(message = "Tag name is required")
        @Size(max = 50, message = "Tag name must not exceed 50 characters") String> tags
) {}
