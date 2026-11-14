package com.social.likes.service;

import com.social.likes.dto.LikeCountResponse;
import com.social.likes.event.EventTypes;
import com.social.likes.mapper.LikeMapper;
import com.social.likes.repository.PostLikeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LikeService {

    private final PostLikeRepository likeRepository;
    private final KnownPostService knownPostService;
    private final OutboxService outboxService;

    public LikeService(PostLikeRepository likeRepository, KnownPostService knownPostService,
                       OutboxService outboxService) {
        this.likeRepository = likeRepository;
        this.knownPostService = knownPostService;
        this.outboxService = outboxService;
    }

    /** Idempotente: curtir duas vezes não cria dois likes nem publica dois eventos. */
    @Transactional
    public void like(UUID postId, String userId) {
        knownPostService.requireExists(postId);
        if (likeRepository.insertIfAbsent(postId, userId) == 1) {
            // aggregateId = postId: os eventos de um mesmo post caem na mesma partição (ordem garantida).
            outboxService.saveEvent(EventTypes.LIKE_AGGREGATE, postId.toString(),
                    EventTypes.LIKE_ADDED, LikeMapper.toAddedEvent(postId, userId));
        }
    }

    /** Idempotente: remover um like inexistente não publica evento. */
    @Transactional
    public void unlike(UUID postId, String userId) {
        if (likeRepository.deleteByPostIdAndUserId(postId, userId) == 1) {
            outboxService.saveEvent(EventTypes.LIKE_AGGREGATE, postId.toString(),
                    EventTypes.LIKE_REMOVED, LikeMapper.toRemovedEvent(postId, userId));
        }
    }

    @Transactional(readOnly = true)
    public LikeCountResponse count(UUID postId) {
        return LikeMapper.toCountResponse(postId, likeRepository.countByPostId(postId));
    }
}
