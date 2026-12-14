package com.loay.engine.controller;

import com.loay.engine.dto.request.CreatePostRequest;
import com.loay.engine.dto.request.UpdatePostRequest;
import com.loay.engine.dto.response.CursorPageResponse;
import com.loay.engine.dto.response.MyPostResponse;
import com.loay.engine.dto.response.PageResponse;
import com.loay.engine.dto.response.PostDetailResponse;
import com.loay.engine.dto.response.PostSummaryResponse;
import com.loay.engine.entity.enums.PostStatus;
import com.loay.engine.exception.BusinessRuleException;
import com.loay.engine.service.PostService;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping("/users/{userId}/posts")
    public ResponseEntity<PostDetailResponse> createPost(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody CreatePostRequest request) {

        PostDetailResponse response = postService.createPost(userId, request);
        if (response.status() == PostStatus.PUBLISHED) {
            URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/v1/posts/{slug}")
                    .encode()
                    .buildAndExpand(response.slug())
                    .toUri();
            return ResponseEntity.created(location).body(response);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/users/{userId}/posts/{postId}")
    public ResponseEntity<PostDetailResponse> updatePost(
            @PathVariable("userId") UUID userId,
            @PathVariable("postId") Long postId,
            @Valid @RequestBody UpdatePostRequest request) {

        return ResponseEntity.ok(postService.updatePost(userId, postId, request));
    }

    @GetMapping("/users/{userId}/posts")
    public ResponseEntity<PageResponse<MyPostResponse>> getMyPosts(
            @PathVariable("userId") UUID userId,
            @RequestParam(name = "status", required = false) PostStatus status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        return ResponseEntity.ok(postService.getMyPosts(userId, status, page, size));
    }

    @PostMapping("/users/{userId}/posts/{postId}/likes/toggle")
    public ResponseEntity<Map<String, Boolean>> toggleLike(
            @PathVariable("userId") UUID userId,
            @PathVariable("postId") Long postId) {

        boolean liked = postService.toggleLike(userId, postId);
        return ResponseEntity.ok(Map.of("liked", liked));
    }

    @DeleteMapping("/users/{userId}/posts/{postId}")
    public ResponseEntity<Void> deletePost(
            @PathVariable("userId") UUID userId,
            @PathVariable("postId") Long postId) {

        postService.deletePost(userId, postId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/posts/{slug}")
    public ResponseEntity<PostDetailResponse> getPostBySlug(@PathVariable("slug") String slug) {
        return ResponseEntity.ok(postService.getPostBySlug(slug));
    }

    @GetMapping("/posts")
    public ResponseEntity<CursorPageResponse<PostSummaryResponse>> getPublishedPosts(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "tag", required = false) String tag,
            @RequestParam(name = "cursor", required = false) String cursor,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        LocalDateTime cursorDate = null;
        Long cursorId = null;
        if (cursor != null) {
            String[] parts = cursor.split(",", -1);
            if (parts.length != 2) {
                throw new BusinessRuleException("Invalid cursor");
            }
            try {
                cursorDate = LocalDateTime.parse(parts[0]);
                cursorId = Long.valueOf(parts[1]);
            } catch (DateTimeParseException | NumberFormatException ex) {
                throw new BusinessRuleException("Invalid cursor");
            }
        }

        return ResponseEntity.ok(postService.getPublishedPosts(keyword, tag, cursorDate, cursorId, size));
    }
}
