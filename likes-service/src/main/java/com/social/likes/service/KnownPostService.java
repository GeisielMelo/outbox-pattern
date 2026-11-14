package com.social.likes.service;

import com.social.likes.event.EventMetadata;
import com.social.likes.event.EventTypes;
import com.social.likes.event.PostCreatedEvent;
import com.social.likes.exception.ResourceNotFoundException;
import com.social.likes.repository.KnownPostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Mantém e consulta a réplica local dos posts existentes. */
@Service
public class KnownPostService {

    private static final Logger log = LoggerFactory.getLogger(KnownPostService.class);

    private final KnownPostRepository knownPostRepository;
    private final InboxService inboxService;

    public KnownPostService(KnownPostRepository knownPostRepository, InboxService inboxService) {
        this.knownPostRepository = knownPostRepository;
        this.inboxService = inboxService;
    }

    @Transactional
    public void handlePostEvent(EventMetadata metadata, PostCreatedEvent event) {
        if (!inboxService.registerIfNew(metadata)) {
            log.info("Evento {} ({}) já processado, ignorando", metadata.eventId(), metadata.eventType());
            return;
        }
        if (EventTypes.POST_CREATED.equals(metadata.eventType())) {
            knownPostRepository.insertIfAbsent(event.postId(), event.createdAt());
            log.info("Post {} replicado localmente", event.postId());
        }
    }

    /** Falha com 404 se o post não existe (ou ainda não foi replicado). */
    @Transactional(readOnly = true)
    public void requireExists(UUID postId) {
        if (!knownPostRepository.existsById(postId)) {
            throw new ResourceNotFoundException(
                    "Post " + postId + " não encontrado (ou ainda não replicado; tente novamente em instantes)");
        }
    }
}
