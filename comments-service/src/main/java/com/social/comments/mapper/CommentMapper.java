package com.social.comments.mapper;

import com.social.comments.dto.CommentResponse;
import com.social.comments.dto.CreateCommentRequest;
import com.social.comments.event.CommentCreatedEvent;
import com.social.comments.event.CommentDeletedEvent;
import com.social.comments.model.Comment;

import java.util.UUID;

/** Conversões entre a entidade Comment, os DTOs da API e os eventos publicados. */
public final class CommentMapper {

    private CommentMapper() {
    }

    public static Comment toEntity(UUID postId, CreateCommentRequest request) {
        return new Comment(postId, request.author(), request.content());
    }

    public static CommentResponse toResponse(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getPostId(), comment.getAuthor(),
                comment.getContent(), comment.getCreatedAt());
    }

    public static CommentCreatedEvent toCreatedEvent(Comment comment) {
        return new CommentCreatedEvent(comment.getId(), comment.getPostId(), comment.getAuthor(),
                comment.getCreatedAt());
    }

    public static CommentDeletedEvent toDeletedEvent(Comment comment) {
        return new CommentDeletedEvent(comment.getId(), comment.getPostId());
    }
}
