package com.loay.engine.dto.response;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record PostSummaryResponse(
        Long id,
        String title,
        String slug,
        String content,
        UUID authorId,
        String authorUsername,
        long likeCount,
        Set<String> tags,
        LocalDateTime publishedAt
) {}
