package com.loay.engine.dto.response;


import com.loay.engine.entity.enums.PostStatus;

import java.time.LocalDateTime;
import java.util.Set;

public record MyPostResponse(
        Long id,
        String title,
        String slug,
        String content,
        PostStatus status,
        long likeCount,
        Set<String> tags,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime publishedAt
) {
}
