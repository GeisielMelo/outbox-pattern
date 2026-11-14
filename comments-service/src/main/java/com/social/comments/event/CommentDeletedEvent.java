package com.social.comments.event;

import java.util.UUID;

/** Publicado em outbox.event.comment. */
public record CommentDeletedEvent(UUID commentId, UUID postId) {
}
