package com.loay.engine.dto.response;

import java.util.List;
import java.util.function.Function;

public record CursorPageResponse<T>(
        List<T> content,
        String nextCursor,
        boolean hasNext
) {
    public static <T> CursorPageResponse<T> from(
            List<T> content,
            boolean hasNext,
            Function<T, String> cursorExtractor
    ) {

        String nextCursor = hasNext
                ? cursorExtractor.apply(content.getLast())
                : null;

        return new CursorPageResponse<>(
                content,
                nextCursor,
                hasNext
        );
    }
}