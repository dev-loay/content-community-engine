package com.loay.engine.controller;

import com.loay.engine.dto.request.CreateCommentRequest;
import com.loay.engine.dto.request.UpdateCommentRequest;
import com.loay.engine.dto.response.CommentResponse;
import com.loay.engine.dto.response.CursorPageResponse;
import com.loay.engine.exception.BusinessRuleException;
import com.loay.engine.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/users/{userId}/posts/{postId}/comments")
    public ResponseEntity<CommentResponse> createComment(
            @PathVariable("userId") UUID userId,
            @PathVariable("postId") Long postId,
            @Valid @RequestBody CreateCommentRequest request) {

        CommentResponse response = commentService.createComment(userId, postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/users/{userId}/comments/{commentId}")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable("userId") UUID userId,
            @PathVariable("commentId") Long commentId,
            @Valid @RequestBody UpdateCommentRequest request) {

        return ResponseEntity.ok(commentService.updateComment(userId, commentId, request));
    }

    @DeleteMapping("/users/{userId}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable("userId") UUID userId,
            @PathVariable("commentId") Long commentId) {

        commentService.deleteComment(userId, commentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/posts/{postId}/comments")
    public ResponseEntity<CursorPageResponse<CommentResponse>> getPostComments(
            @PathVariable("postId") Long postId,
            @RequestParam(name = "cursor", required = false) String cursor,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        Cursor position = parseCursor(cursor);
        return ResponseEntity.ok(commentService.getPostComments(postId, position.date(), position.id(), size));
    }

    @GetMapping("/comments/{commentId}/replies")
    public ResponseEntity<CursorPageResponse<CommentResponse>> getCommentReplies(
            @PathVariable("commentId") Long commentId,
            @RequestParam(name = "cursor", required = false) String cursor,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        Cursor position = parseCursor(cursor);
        return ResponseEntity.ok(commentService.getCommentReplies(commentId, position.date(), position.id(), size));
    }

    private static Cursor parseCursor(String cursor) {
        if (cursor == null) {
            return new Cursor(null, null);
        }

        String[] parts = cursor.split(",", -1);
        if (parts.length != 2) {
            throw new BusinessRuleException("Invalid cursor");
        }
        try {
            return new Cursor(LocalDateTime.parse(parts[0]), Long.valueOf(parts[1]));
        } catch (DateTimeParseException | NumberFormatException ex) {
            throw new BusinessRuleException("Invalid cursor");
        }
    }

    private record Cursor(LocalDateTime date, Long id) {}
}
