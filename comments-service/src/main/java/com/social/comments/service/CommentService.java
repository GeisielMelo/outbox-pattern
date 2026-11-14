package com.social.comments.service;

import com.social.comments.dto.CommentResponse;
import com.social.comments.dto.CreateCommentRequest;
import com.social.comments.event.EventTypes;
import com.social.comments.exception.ResourceNotFoundException;
import com.social.comments.mapper.CommentMapper;
import com.social.comments.model.Comment;
import com.social.comments.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final KnownPostService knownPostService;
    private final OutboxService outboxService;

    public CommentService(CommentRepository commentRepository, KnownPostService knownPostService,
                          OutboxService outboxService) {
        this.commentRepository = commentRepository;
        this.knownPostService = knownPostService;
        this.outboxService = outboxService;
    }

    @Transactional
    public CommentResponse create(UUID postId, CreateCommentRequest request) {
        knownPostService.requireExists(postId);
        Comment comment = commentRepository.save(CommentMapper.toEntity(postId, request));
        // aggregateId = postId: os eventos de um mesmo post caem na mesma partição (ordem garantida).
        outboxService.saveEvent(EventTypes.COMMENT_AGGREGATE, postId.toString(),
                EventTypes.COMMENT_CREATED, CommentMapper.toCreatedEvent(comment));
        return CommentMapper.toResponse(comment);
    }

    @Transactional
    public void delete(UUID commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comentário não encontrado: " + commentId));
        commentRepository.delete(comment);
        outboxService.saveEvent(EventTypes.COMMENT_AGGREGATE, comment.getPostId().toString(),
                EventTypes.COMMENT_DELETED, CommentMapper.toDeletedEvent(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> findByPost(UUID postId) {
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream()
                .map(CommentMapper::toResponse)
                .toList();
    }
}
