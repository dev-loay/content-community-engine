package com.loay.engine.specification;

import com.loay.engine.entity.Post;
import com.loay.engine.entity.Tag;
import com.loay.engine.entity.User;
import com.loay.engine.entity.enums.PostStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;


public class PostSpecifications {

    public static Specification<Post> hasStatus(PostStatus status){
        return (root, query, cb) ->
                 cb.equal(
                         root.get("status"),
                         status
                );
    }

    public static Specification<Post> postContains(String keyword){

        String pattern = "%" + keyword.toLowerCase(Locale.ROOT) + "%";

        return (root, query, cb) -> {

            Predicate titleContains = cb.like(
                    cb.lower(root.get("title")),
                    pattern
            );

            Predicate contentContains = cb.like(
                    cb.lower(root.get("content")),
                    pattern
            );

            return cb.or(titleContains, contentContains);
        };
    }

    public static Specification<Post> hasTag(String tagName){
        return (root, query, cb) -> {

            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<Post> post = subquery.from(Post.class);
            Join<Post, Tag> tag = post.join("tags");
            subquery.select(cb.literal(1));

            subquery.where(
                    cb.equal(root.get("id"), post.get("id")),
                    cb.equal(tag.get("name"), tagName)
            );

            return cb.exists(subquery);
        };
    }

    public static Specification<Post> afterCursor(LocalDateTime cursorDate, Long cursorId){
        return (root, query, cb) -> {

            Predicate publishedBefore = cb.lessThan(
                    root.get("publishedAt"),
                    cursorDate
            );

            Predicate publishedAt = cb.equal(
                    root.get("publishedAt"),
                    cursorDate
            );

            Predicate idLessThan = cb.lessThan(
                    root.get("id"),
                    cursorId
            );

            return cb.or(
                    publishedBefore,
                    cb.and(
                            publishedAt,
                            idLessThan
                    )
            );
        };
    }

    public static Specification<Post> publishedFeed(
            String keyword, String tag, LocalDateTime cursorDate,Long cursorId
    ){
        Specification<Post> spec = PostSpecifications.hasStatus(PostStatus.PUBLISHED);
        if (keyword != null && !keyword.isBlank()){
            spec = spec.and(postContains(keyword));
        }

        if (tag != null && !tag.isBlank()){
            spec = spec.and(hasTag(tag));
        }

        if (cursorDate != null){
            spec = spec.and(afterCursor(cursorDate, cursorId));
        }

        return spec;
    }
}
