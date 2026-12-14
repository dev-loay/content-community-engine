package com.loay.engine.dto.response;

import com.loay.engine.entity.enums.PostStatus;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record PostDetailResponse(
        Long id,
        String title,
        String slug,
        String content,
        PostStatus status,
        UUID authorId,
        String authorUsername,
        long likeCount,
        Set<String> tags,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
