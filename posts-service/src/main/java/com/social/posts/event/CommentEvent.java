package com.social.posts.event;

import java.util.UUID;

/**
 * Consumido de outbox.event.comment (CommentCreated e CommentDeleted).
 * Só os campos que este serviço usa; os demais são ignorados.
 */
public record CommentEvent(UUID commentId, UUID postId) {
}
