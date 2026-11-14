package com.social.comments.event;

import java.time.Instant;
import java.util.UUID;

/** Publicado em outbox.event.comment. */
public record CommentCreatedEvent(UUID commentId, UUID postId, String author, Instant createdAt) {
}
