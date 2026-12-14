package com.loay.engine.repository;

import com.loay.engine.entity.PostLike;
import com.loay.engine.entity.PostLikeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostLikeRepository extends JpaRepository<PostLike, PostLikeId> {

    @Modifying
    @Query("""
    DELETE FROM PostLike pl
    WHERE pl.id = :id
    """)
    int deleteLikeById(@Param("id") PostLikeId id);
}
