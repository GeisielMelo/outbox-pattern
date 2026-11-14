package com.social.posts.service;

import com.social.posts.event.CommentEvent;
import com.social.posts.event.EventMetadata;
import com.social.posts.event.EventTypes;
import com.social.posts.event.LikeEvent;
import com.social.posts.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Mantém os contadores de comentários e likes dos posts a partir dos eventos dos outros serviços. */
@Service
public class PostEngagementService {

    private static final Logger log = LoggerFactory.getLogger(PostEngagementService.class);

    private final PostRepository postRepository;
    private final InboxService inboxService;

    public PostEngagementService(PostRepository postRepository, InboxService inboxService) {
        this.postRepository = postRepository;
        this.inboxService = inboxService;
    }

    @Transactional
    public void handleCommentEvent(EventMetadata metadata, CommentEvent event) {
        if (!inboxService.registerIfNew(metadata)) {
            log.info("Evento {} ({}) já processado, ignorando", metadata.eventId(), metadata.eventType());
            return;
        }
        switch (metadata.eventType()) {
            case EventTypes.COMMENT_CREATED -> updateCommentCount(event.postId(), 1, metadata);
            case EventTypes.COMMENT_DELETED -> updateCommentCount(event.postId(), -1, metadata);
            default -> log.debug("Tipo de evento ignorado: {}", metadata.eventType());
        }
    }

    @Transactional
    public void handleLikeEvent(EventMetadata metadata, LikeEvent event) {
        if (!inboxService.registerIfNew(metadata)) {
            log.info("Evento {} ({}) já processado, ignorando", metadata.eventId(), metadata.eventType());
            return;
        }
        switch (metadata.eventType()) {
            case EventTypes.LIKE_ADDED -> updateLikeCount(event.postId(), 1, metadata);
            case EventTypes.LIKE_REMOVED -> updateLikeCount(event.postId(), -1, metadata);
            default -> log.debug("Tipo de evento ignorado: {}", metadata.eventType());
        }
    }

    private void updateCommentCount(UUID postId, long delta, EventMetadata metadata) {
        logResult(postRepository.incrementCommentCount(postId, delta), postId, metadata);
    }

    private void updateLikeCount(UUID postId, long delta, EventMetadata metadata) {
        logResult(postRepository.incrementLikeCount(postId, delta), postId, metadata);
    }

    private void logResult(int updatedRows, UUID postId, EventMetadata metadata) {
        if (updatedRows == 0) {
            log.warn("Evento {} referencia post inexistente {}", metadata.eventType(), postId);
        } else {
            log.info("Processado {} para o post {}", metadata.eventType(), postId);
        }
    }
}
