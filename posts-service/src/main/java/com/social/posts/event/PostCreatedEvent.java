package com.social.posts.event;

import java.time.Instant;
import java.util.UUID;

/** Publicado em outbox.event.post. */
public record PostCreatedEvent(UUID postId, String author, String title, Instant createdAt) {
}
