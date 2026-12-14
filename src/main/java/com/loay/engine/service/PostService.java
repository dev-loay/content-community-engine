package com.loay.engine.service;

import com.loay.engine.dto.request.CreatePostRequest;
import com.loay.engine.dto.request.UpdatePostRequest;
import com.loay.engine.dto.response.*;
import com.loay.engine.entity.*;
import com.loay.engine.entity.enums.PostStatus;
import com.loay.engine.exception.BusinessRuleException;
import com.loay.engine.exception.ForbiddenOperationException;
import com.loay.engine.exception.ResourceNotFoundException;
import com.loay.engine.mapper.PostMapper;
import com.loay.engine.repository.PostLikeRepository;
import com.loay.engine.repository.PostRepository;
import com.loay.engine.repository.TagRepository;
import com.loay.engine.repository.UserRepository;
import com.loay.engine.specification.PostSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private static final int MAX_SLUG_LENGTH = 200;

    private final PostRepository postRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PostMapper postMapper;
    private final TagRepository tagRepository;
    private final PostLikeRepository postLikeRepository;

    @Transactional
    public PostDetailResponse createPost(UUID authorId, CreatePostRequest request) {
        User author = userService.getUserEntityById(authorId);
        Post post = postMapper.toEntity(request);
        post.setUser(author);
        post.setSlug(generateSlug(request.title()));
        if (post.getStatus() == PostStatus.PUBLISHED) {
            post.setPublishedAt(LocalDateTime.now());
        }

        updateTags(post, request.tags());
        return postMapper.toResponse(postRepository.saveAndFlush(post));
    }

    @Transactional
    public PostDetailResponse updatePost(UUID authorId, Long postId, UpdatePostRequest request){
        Post post = getPostAndVerifyOwnership(authorId, postId);
        postMapper.updatePost(request, post);

        if (post.getStatus() == PostStatus.PUBLISHED && post.getPublishedAt() == null){
            post.setPublishedAt(LocalDateTime.now());
        }

        updateTags(post, request.tags());
        postRepository.flush();
        return postMapper.toResponse(post);
    }

    public PostDetailResponse getPostBySlug(String slug){
        Post post = postRepository.findBySlugAndStatus(slug, PostStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "slug", slug));

        return postMapper.toResponse(post);
    }

    public CursorPageResponse<PostSummaryResponse> getPublishedPosts
            (String keyword, String tag, LocalDateTime cursorDate,Long cursorId, int size){

        if (size < 1 || size > 100) {
            throw new BusinessRuleException("Page size must be between 1 and 100");
        }

        if ((cursorDate == null) != (cursorId == null)) {
            throw new BusinessRuleException("Cursor date and ID must be provided together");
        }

        Specification<Post> spec = PostSpecifications.publishedFeed(
                keyword, tag, cursorDate, cursorId
        );

        Sort sort = Sort.by(
                Sort.Order.desc("publishedAt"),
                Sort.Order.desc("id")
        );

        List<Post> posts = postRepository.findBy(
                spec,
                query -> query
                        .sortBy(sort)
                        .limit(size + 1)
                        .all()
        );

        boolean hasNext = posts.size() > size;

        posts = hasNext
                ? posts.subList(0, size)
                : posts;

        List<PostSummaryResponse> responses =
                postMapper.toSummaryResponseList(posts);

        return CursorPageResponse.from(
                responses,
                hasNext,
                post -> post.publishedAt() + "," + post.id());
    }

    public PageResponse<MyPostResponse> getMyPosts(UUID authorId, PostStatus status, int pageNumber, int size){

        if (pageNumber < 0) {
            throw new BusinessRuleException(
                    "Page number must be greater than or equal to 0"
            );
        }

        if (size < 1 || size > 100) {
            throw new BusinessRuleException(
                    "Page size must be between 1 and 100"
            );
        }

        Sort sort = Sort.by(
                Sort.Order.desc("updatedAt"),
                Sort.Order.desc("id")
        );
        Pageable pageable = PageRequest.of(pageNumber, size, sort);

        Page<Post> posts;
        if (status != null){
            posts = postRepository.findAllByUserIdAndStatus(authorId, status, pageable);
        } else {
            posts = postRepository.findAllByUserId(authorId, pageable);
        }

        return PageResponse.from(
                posts.map(postMapper::toMyPostResponse)
        );
    }

    @Transactional
    public boolean toggleLike(UUID userId, Long postId){
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", postId));

        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessRuleException(
                    "Only published posts can be liked"
            );
        }

        User user = userService.getUserEntityById(userId);

        PostLikeId postLikeId = new PostLikeId(postId, userId);

        if (postLikeRepository.existsById(postLikeId)){
            if (postLikeRepository.deleteLikeById(postLikeId) == 1) {
                postRepository.decrementLikeCount(postId);
            }
            return false;
        }

        PostLike postLike = new PostLike();
        postLike.setPost(post);
        postLike.setUser(user);
        postLikeRepository.save(postLike);
        postRepository.incrementLikeCount(postId);
        return true;
    }

    @Transactional
    public void deletePost(UUID authorId, Long postId) {
        Post post = getPostAndVerifyOwnership(authorId, postId);
        postRepository.delete(post);
    }


    /////Local Methods
    private void updateTags(Post post, Set<String> names) {
        if (names == null) {
            return;
        }

        Set<Tag> tags = Set.of();
        if (!names.isEmpty()) {
            names.stream().sorted().forEach(tagRepository::insertIfAbsent);
            tags = tagRepository.findAllByNameIn(names);
        }

        post.getTags().clear();
        post.getTags().addAll(tags);
    }
    private static String generateSlug(String title) {
        String base = Normalizer.normalize(title.toLowerCase(Locale.ROOT), Normalizer.Form.NFC)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-|-$", "");
        String suffix = "-" + UUID.randomUUID();
        int maxBaseLength = MAX_SLUG_LENGTH - suffix.length();
        if (base.codePointCount(0, base.length()) > maxBaseLength) {
            base = base.substring(0, base.offsetByCodePoints(0, maxBaseLength)).replaceFirst("-$", "");
        }
        return (base.isEmpty() ? "post" : base) + suffix;
    }
    private Post getPostAndVerifyOwnership(UUID authorId, Long postId){
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", postId));

        if (!post.getUser().getId().equals(authorId)){
            throw new ForbiddenOperationException("You do not have permission to access or modify this post");
        }
        return post;
    }

}
