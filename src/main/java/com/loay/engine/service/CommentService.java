package com.loay.engine.service;

import com.loay.engine.dto.request.CreateCommentRequest;
import com.loay.engine.dto.request.UpdateCommentRequest;
import com.loay.engine.dto.response.CommentResponse;
import com.loay.engine.entity.Comment;
import com.loay.engine.entity.Post;
import com.loay.engine.entity.User;
import com.loay.engine.entity.enums.PostStatus;
import com.loay.engine.exception.BusinessRuleException;
import com.loay.engine.exception.ForbiddenOperationException;
import com.loay.engine.exception.ResourceNotFoundException;
import com.loay.engine.mapper.CommentMapper;
import com.loay.engine.repository.CommentRepository;
import com.loay.engine.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserService userService;
    private final CommentMapper commentMapper;

    @Transactional
    public CommentResponse createComment(UUID authorId, Long postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", postId));
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessRuleException("Only published posts can be commented on");
        }

        User author = userService.getUserEntityById(authorId);
        Comment comment = commentMapper.toEntity(request);
        comment.setPost(post);
        comment.setUser(author);

        Long parentCommentId = request.parentCommentId();
        if (parentCommentId != null) {
            Comment parent = commentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", parentCommentId));
            if (!parent.getPost().getId().equals(postId)) {
                throw new BusinessRuleException("Parent comment must belong to the same post");
            }
            if (parent.getParentComment() != null){
                throw new BusinessRuleException("Replies are only allowed on top-level comments");
            }
            comment.setParentComment(parent);
        }

        return commentMapper.toResponse(commentRepository.saveAndFlush(comment));
    }

    @Transactional
    public CommentResponse updateComment(UUID userId, Long commentId, UpdateCommentRequest request){
        Comment comment = getCommentAndVerifyOwnership(userId, commentId);

        commentMapper.updateEntityFromRequest(request, comment);
        commentRepository.flush();
        return commentMapper.toResponse(comment);
    }

    @Transactional
    public void deleteComment(UUID userId, Long commentId){
        Comment comment = getCommentAndVerifyOwnership(userId, commentId);
        commentRepository.delete(comment);
    }

    private Comment getCommentAndVerifyOwnership(UUID userId, Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Comment", "id", commentId
                ));

        if (!comment.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException(
                    "You can only manage your own comments"
            );
        }

        return comment;
    }
}
