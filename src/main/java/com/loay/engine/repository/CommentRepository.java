package com.loay.engine.repository;

import com.loay.engine.entity.Comment;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {


    @EntityGraph(attributePaths = {"user"})
    @Query("""
    SELECT c FROM Comment c
    WHERE c.post.id = :postId
    AND c.parentComment IS NULL
    AND (
        :cursorId IS NULL
        OR c.createdAt < :cursorDate
        OR (c.createdAt = :cursorDate AND c.id < :cursorId)
    )
    ORDER BY c.createdAt DESC, c.id DESC
    """)
    List<Comment> findPostComments(
            @Param("postId") Long postId,
            @Param("cursorDate") LocalDateTime cursorDate,
            @Param("cursorId") Long cursorId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"user"})
    @Query("""
    SELECT c FROM Comment c
    WHERE c.parentComment.id = :commentId
    AND (
        :cursorId IS NULL
        OR c.createdAt > :cursorDate
        OR (c.createdAt = :cursorDate AND c.id > :cursorId)
    )
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    List<Comment> findCommentReplies(
            @Param("commentId") Long commentId,
            @Param("cursorDate") LocalDateTime cursorDate,
            @Param("cursorId") Long cursorId,
            Pageable pageable
    );
}
