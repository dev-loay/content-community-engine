package com.loay.engine.repository;

import com.loay.engine.entity.Post;
import com.loay.engine.entity.enums.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, Long>, JpaSpecificationExecutor<Post> {

    @EntityGraph(attributePaths = {"user", "tags"})
    Optional<Post> findBySlugAndStatus(String slug, PostStatus status);

    Page<Post> findAllByUserId(UUID userId, Pageable pageable);

    Page<Post> findAllByUserIdAndStatus(UUID userId, PostStatus status, Pageable pageable);

    @Modifying
    @Query("""
    UPDATE Post p
    SET p.likeCount = p.likeCount + 1
    WHERE p.id = :postId
    """)
    int incrementLikeCount(@Param("postId") Long postId);


    @Modifying
    @Query("""
    UPDATE Post p
    SET p.likeCount = p.likeCount - 1
    WHERE p.id = :postId
    AND p.likeCount > 0
    """)
    int decrementLikeCount(@Param("postId") Long postId);
}
